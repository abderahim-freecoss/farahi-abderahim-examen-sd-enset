package ma.enset.bank;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public record McpReadTool(String name, String description, Supplier<String> read) {
    public static final String VERSION = "2025-03-26";

    public Map<String, Object> handle(Map<String, Object> request) {
        Object id = request.get("id");
        if (id == null) {
            return null;
        }
        if (!"2.0".equals(request.get("jsonrpc"))) {
            return error(id, -32600, "Requête JSON-RPC invalide");
        }

        Object result;
        String method = String.valueOf(request.get("method"));
        switch (method) {
            case "initialize" -> result = Map.of("protocolVersion", VERSION,
                    "capabilities", Map.of("tools", Map.of()),
                    "serverInfo", Map.of("name", name, "version", "1.0.0"));
            case "ping" -> result = Map.of();
            case "tools/list" -> result = Map.of("tools", List.of(Map.of(
                    "name", name, "description", description,
                    "inputSchema", Map.of("type", "object", "properties", Map.of(), "additionalProperties", false),
                    "annotations", Map.of("readOnlyHint", true))));
            case "tools/call" -> {
                if (!(request.get("params") instanceof Map<?, ?> params) || !name.equals(params.get("name"))) {
                    return error(id, -32602, "Outil inconnu");
                }
                if (params.get("arguments") != null
                        && (!(params.get("arguments") instanceof Map<?, ?> arguments) || !arguments.isEmpty())) {
                    return error(id, -32602, "Cet outil ne prend aucun argument");
                }
                result = Map.of("content", List.of(Map.of("type", "text", "text", read.get())));
            }
            default -> { return error(id, -32601, "Méthode inconnue"); }
        }
        return Map.of("jsonrpc", "2.0", "id", id, "result", result);
    }

    private Map<String, Object> error(Object id, int code, String message) {
        return Map.of("jsonrpc", "2.0", "id", id, "error", Map.of("code", code, "message", message));
    }
}
