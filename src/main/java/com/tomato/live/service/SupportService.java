
package com.tomato.live.service;

import java.util.Map;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.tomato.live.dto.SupportRequest;
import com.tomato.live.dto.SupportResponse;
import com.tomato.live.entity.Order;
import com.tomato.live.repository.OrderRepository;

@Service
public class SupportService {

    private final OrderRepository orderRepository;
    private final RestClient restClient;
    private final JsonMapper objectMapper;
    private final String model;
    private final boolean groqApiKeyConfigured;

    public SupportService(
            OrderRepository orderRepository,
            JsonMapper objectMapper,
            @Value("${groq.api.url}") String apiUrl,
            @Value("${groq.model}") String model,
            @Value("${GROQ_API_KEY:}") String apiKey) {


            this.orderRepository = orderRepository;
            this.objectMapper = objectMapper;
            this.model = model;
            this.groqApiKeyConfigured = !apiKey.isBlank();

            RestClient.Builder builder = RestClient.builder()
                    .baseUrl(apiUrl)
                    .defaultHeader(HttpHeaders.CONTENT_TYPE,
                            MediaType.APPLICATION_JSON_VALUE);

            if (groqApiKeyConfigured) {
                builder.defaultHeader(HttpHeaders.AUTHORIZATION,
                        "Bearer " + apiKey);
            }

            this.restClient = builder.build();
        }

    @Transactional(readOnly = true)
    public SupportResponse answerQuestion(SupportRequest request) {

        if (!groqApiKeyConfigured) {
            throw new IllegalStateException(
                    "AI support is unavailable. GROQ_API_KEY is not configured.");
        }

        UUID orderId = request.getOrderId();

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        String context = "Order ID: " + order.getId()
                + "\nOrder status: " + order.getStatus()
                + "\nOrder total: " + order.getTotal();

        String systemPrompt = """
                You are Tomato Live's customer support assistant.

                Rules:
                1. Be polite, concise and helpful.
                2. Use ONLY the supplied order information.
                3. Never invent delivery times, locations,
                   payment details or operational events.
                4. Do not assume a carrier or facility.
                5. Explain order statuses accurately.
                6. If information is unavailable, say so honestly.
                7. Do not promise future updates or actions.
                8. Use simple English.
                """;

        Map<String, Object> payload = Map.of(
                "model", model,
                "messages", new Object[] {
                        Map.of("role", "system",
                                "content", systemPrompt),
                        Map.of("role", "user",
                                "content", context
                                        + "\n\nCustomer question: "
                                        + request.getQuestion())
                },
                "temperature", 0.3,
                "max_completion_tokens", 300
        );

        try {
    byte[] responseBytes = restClient.post()
            .body(payload)
            .retrieve()
            .body(byte[].class);

    String response = new String(
            responseBytes, StandardCharsets.UTF_8);

    JsonNode json = objectMapper.readTree(response);

            String answer = json.path("choices")
                    .path(0)
                    .path("message")
                    .path("content")
                    .asText();

            if (containsUnsupportedClaims(answer)) {
                answer = "Your order " + orderId
                        + " is currently " + order.getStatus()
                        + ". We don't have verified delivery location or timing information available right now.";
            }
            if (answer.isBlank()) {
                throw new IllegalStateException(
                        "Groq returned an empty response");
            }

            return new SupportResponse(orderId, answer);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to generate AI support response",
                    exception);
        }
    }
    private boolean containsUnsupportedClaims(String answer) {

        String text = answer.toLowerCase();

        String[] unsupportedTerms = {
            "carrier",
            "facility",
            "tracking page",
            "delivery partner",
            "driver has collected",
            "on its way",
            "in transit",
            "will arrive",
            "will be delivered"
        };

        for (String term : unsupportedTerms) {
            if (text.contains(term)) {
                return true;
            }
        }

        return false;
    }
}
