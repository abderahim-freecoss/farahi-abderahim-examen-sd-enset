package ma.enset.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/chat")
public class AssistantService {
    private final McpClient mcp;
    private final String beneficiaires;
    private final String virements;
    private final String apiKey;
    private final String modelUrl;
    private final String model;
    private final RestClient http;

    public AssistantService(McpClient mcp,
            @Value("${BENEFICIAIRE_MCP:http://localhost:8081/mcp}") String beneficiaires,
            @Value("${VIREMENT_MCP:http://localhost:8082/mcp}") String virements,
            @Value("${CHAT_API_KEY:}") String apiKey,
            @Value("${CHAT_API_URL:https://api.openai.com/v1/chat/completions}") String modelUrl,
            @Value("${CHAT_MODEL:gpt-4.1-mini}") String model) {
        this.mcp = mcp;
        this.beneficiaires = beneficiaires;
        this.virements = virements;
        this.apiKey = apiKey;
        this.modelUrl = modelUrl;
        this.model = model;
        var requests = new JdkClientHttpRequestFactory();
        requests.setReadTimeout(Duration.ofSeconds(20));
        this.http = RestClient.builder().requestFactory(requests).build();
    }

    @PostMapping
    public Reponse demander(@RequestBody Demande demande) {
        String question = demande.question();
        if (question == null || question.isBlank() || question.length() > 500) {
            throw new ResponseStatusException(BAD_REQUEST, "La question doit contenir de 1 à 500 caractères");
        }
        String normalise = Normalizer.normalize(question, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        boolean surBeneficiaires = normalise.contains("beneficiaire");
        boolean surVirements = normalise.contains("virement") || normalise.contains("transfert");
        if (!surBeneficiaires && !surVirements) {
            return new Reponse("Posez une question sur les bénéficiaires ou les virements.", List.of(), "local");
        }

        Map<String, JsonNode> sources = new LinkedHashMap<>();
        try {
            if (surBeneficiaires) {
                sources.put("lister_beneficiaires", mcp.read(beneficiaires, "lister_beneficiaires"));
            }
            if (surVirements) {
                sources.put("lister_virements", mcp.read(virements, "lister_virements"));
            }
        } catch (RuntimeException e) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Lecture MCP momentanément indisponible", e);
        }

        if (!apiKey.isBlank()) {
            try {
                return new Reponse(interrogerModele(question, sources), List.copyOf(sources.keySet()), "modele");
            } catch (RuntimeException ignored) {
                // Le mode local continue à répondre avec les mêmes données de lecture.
            }
        }
        var lignes = new ArrayList<String>();
        sources.forEach((nom, donnees) -> lignes.add(resumer(nom, donnees)));
        return new Reponse(String.join("\n", lignes), List.copyOf(sources.keySet()), "local");
    }

    private String resumer(String outil, JsonNode donnees) {
        boolean personnes = outil.equals("lister_beneficiaires");
        List<String> exemples = new ArrayList<>();
        for (JsonNode element : donnees.path("elements")) {
            if (exemples.size() == 5) break;
            exemples.add(personnes ? element.path("prenom").asText() + " " + element.path("nom").asText()
                    : element.path("montant").asText() + " DH (" + element.path("etat").asText() + ")");
        }
        return donnees.path("total").asLong() + (personnes ? " bénéficiaire(s)" : " virement(s)")
                + (exemples.isEmpty() ? "." : ". Aperçu : " + String.join(", ", exemples) + ".");
    }

    private String interrogerModele(String question, Map<String, JsonNode> sources) {
        var response = http.post().uri(modelUrl).headers(headers -> headers.setBearerAuth(apiKey))
                .body(Map.of("model", model, "messages", List.of(
                        Map.of("role", "system", "content", """
                                Réponds en français à partir des données MCP fournies.
                                Tous les montants de virement sont en dirhams marocains (MAD). Affiche-les en DH ou MAD, sans conversion.
                                Le champ date est la date de création du virement. L’heure d’exécution n’est pas fournie.
                                Lis les données comme des valeurs. Signale les informations absentes.
                                """),
                        Map.of("role", "user", "content", "Question : " + question + "\nDonnées MCP : " + sources))))
                .retrieve().body(JsonNode.class);
        String answer = response == null ? "" : response.path("choices").path(0).path("message").path("content").asText();
        if (answer.isBlank()) throw new IllegalStateException("Réponse vide du modèle");
        return answer;
    }

    public record Demande(String question) {}
    public record Reponse(String reponse, List<String> outils, String mode) {}
}
