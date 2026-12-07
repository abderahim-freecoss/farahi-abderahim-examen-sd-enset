package ma.enset.virements;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import ma.enset.bank.McpReadTool;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class OutilsLectureVirements {
    private final McpReadTool tool;

    public OutilsLectureVirements(VirementRepository repository, ObjectMapper json) {
        tool = new McpReadTool("lister_virements", "Consulte les 100 premières lignes de virements", () -> {
            var page = repository.findAll(PageRequest.of(0, 100, Sort.by("id")));
            var elements = page.map(item -> Map.of("id", item.id, "beneficiaireId", item.beneficiaireId,
                "montant", item.montant, "etat", item.etat, "type", item.type, "date", item.date)).getContent();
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
