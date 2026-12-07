package ma.enset.beneficiaires;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import ma.enset.bank.McpReadTool;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class OutilsLectureBeneficiaires {
    private final McpReadTool tool;

    public OutilsLectureBeneficiaires(BeneficiaireRepository repository, ObjectMapper json) {
        tool = new McpReadTool("lister_beneficiaires", "Consulte les 100 premières lignes de beneficiaires", () -> {
            var page = repository.findAll(PageRequest.of(0, 100, Sort.by("id")));
            var elements = page.map(item -> Map.of("id", item.id, "nom", item.nom,
                "prenom", item.prenom, "type", item.type)).getContent();
            try {
                return json.writeValueAsString(Map.of("total", page.getTotalElements(), "elements", elements));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Résultat MCP illisible", e);
            }
        });
    }

    @PostMapping(path = "/mcp", consumes = "application/json")
    public ResponseEntity<?> mcp(@RequestHeader(name = "Origin", required = false) String origin,
                                 @RequestBody Map<String, Object> request) {
        if (origin != null) {
            return ResponseEntity.status(403).build();
        }
        var response = tool.handle(request);
        return response == null ? ResponseEntity.accepted().build() : ResponseEntity.ok(response);
    }
}
