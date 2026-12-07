package ma.enset.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class McpClient {
    private final RestClient http;
    private final ObjectMapper json;

    public McpClient(ObjectMapper json) {
        var requests = new JdkClientHttpRequestFactory();
        requests.setReadTimeout(Duration.ofSeconds(8));
        this.http = RestClient.builder().requestFactory(requests).build();
        this.json = json;
    }

    public JsonNode read(String endpoint, String tool) {
        JsonNode init = request(endpoint, 1, "initialize", Map.of("protocolVersion", "2025-03-26",
                "clientInfo", Map.of("name", "chat-bot-service", "version", "1.0.0"),
                "capabilities", Map.of()));
        if (!"2025-03-26".equals(init.path("protocolVersion").asText())) {
            throw new IllegalStateException("Version MCP incompatible");
        }
        http.post().uri(endpoint).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .body(Map.of("jsonrpc", "2.0", "method", "notifications/initialized"))
                .retrieve().toBodilessEntity();

        JsonNode tools = request(endpoint, 2, "tools/list", Map.of()).path("tools");
        for (JsonNode available : tools) {
            if (tool.equals(available.path("name").asText())) {
                JsonNode content = request(endpoint, 3, "tools/call",
                        Map.of("name", tool, "arguments", Map.of())).path("content");
                try {
                    return json.readTree(content.path(0).path("text").asText());
                } catch (java.io.IOException e) {
                    throw new IllegalStateException("Résultat MCP invalide", e);
                }
            }
        }
        throw new IllegalStateException("Outil MCP indisponible");
    }

    private JsonNode request(String endpoint, int id, String method, Map<String, ?> params) {
        var response = http.post().uri(endpoint).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .body(Map.of("jsonrpc", "2.0", "id", id, "method", method, "params", params))
                .retrieve().body(JsonNode.class);
        if (response == null || response.path("id").asInt() != id || !response.has("result")) {
            throw new IllegalStateException("Appel MCP échoué");
        }
        return response.get("result");
    }
}
