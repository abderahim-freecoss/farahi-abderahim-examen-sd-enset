package ma.enset.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
@ConditionalOnProperty(name = "telegram.enabled", havingValue = "true")
public class TelegramBot {
    private static final Logger LOG = LoggerFactory.getLogger(TelegramBot.class);

    private final AssistantService assistant;
    private final RestClient telegram;
    private final Set<String> allowedChats;
    private long offset;

    public TelegramBot(AssistantService assistant,
            @Value("${TELEGRAM_BOT_TOKEN:}") String token,
            @Value("${TELEGRAM_ALLOWED_CHAT_IDS:}") String chatIds) {
        if (!token.matches("[0-9]+:[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("TELEGRAM_BOT_TOKEN est absent ou mal formé");
        }
        this.allowedChats = Arrays.stream(chatIds.split(",")).map(String::trim)
                .filter(id -> id.matches("[0-9]+")).collect(Collectors.toUnmodifiableSet());
        if (allowedChats.isEmpty()) {
            throw new IllegalArgumentException("TELEGRAM_ALLOWED_CHAT_IDS doit contenir un identifiant privé");
        }

        this.assistant = assistant;
        var requests = new JdkClientHttpRequestFactory();
        requests.setReadTimeout(Duration.ofSeconds(35));
        this.telegram = RestClient.builder().baseUrl("https://api.telegram.org/bot" + token)
                .requestFactory(requests).build();
    }

    @Scheduled(fixedDelay = 3000)
    public void poll() {
        try {
            JsonNode updates = call("getUpdates", Map.of("offset", offset, "timeout", 20,
                    "allowed_updates", List.of("message"), "limit", 10));
            for (JsonNode update : updates.path("result")) {
                reply(update.path("message"));
                offset = update.path("update_id").asLong() + 1;
            }
        } catch (RuntimeException ignored) {
            LOG.warn("Telegram indisponible. Le bot réessaiera.");
        }
    }

    private void reply(JsonNode message) {
        JsonNode chat = message.path("chat");
        String id = chat.path("id").asText();
        String question = message.path("text").asText();
        if (!"private".equals(chat.path("type").asText()) || !allowedChats.contains(id) || question.isBlank()) {
            return;
        }

        String answer;
        if (question.equals("/start")) {
            answer = "Bienvenue. Posez une question sur vos bénéficiaires ou vos virements de démonstration.";
        } else {
            try {
                answer = assistant.demander(new AssistantService.Demande(question)).reponse();
            } catch (ResponseStatusException error) {
                answer = error.getReason() == null ? "Lecture indisponible." : error.getReason();
            }
        }
        call("sendMessage", Map.of("chat_id", chat.path("id").asLong(),
                "text", answer.codePoints().limit(4000).collect(StringBuilder::new,
                        StringBuilder::appendCodePoint, StringBuilder::append).toString()));
    }

    private JsonNode call(String method, Map<String, ?> body) {
        JsonNode response = telegram.post().uri("/" + method).body(body).retrieve().body(JsonNode.class);
        if (response == null || !response.path("ok").asBoolean()) {
            throw new IllegalStateException("Réponse Telegram invalide");
        }
        return response;
    }
}
