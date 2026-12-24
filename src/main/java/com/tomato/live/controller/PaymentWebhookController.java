
package com.tomato.live.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;
import com.tomato.live.dto.PaymentWebhookRequest;
import com.tomato.live.service.PaymentWebhookService;
import com.tomato.live.service.PaymentWebhookSignatureService;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

@RestController
@RequestMapping("/api/payments")
public class PaymentWebhookController {

    private final PaymentWebhookSignatureService signatureService;
    private final PaymentWebhookService webhookService;
    private final JsonMapper objectMapper;
    private final Validator validator;

    public PaymentWebhookController(
            PaymentWebhookSignatureService signatureService,
            PaymentWebhookService webhookService,
            JsonMapper objectMapper,
            Validator validator) {

        this.signatureService = signatureService;
        this.webhookService = webhookService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, Object>> handleWebhook(
            @RequestHeader(value = "X-Signature", required = false)
            String signature,
            @RequestBody String rawBody) {

        if (!signatureService.isValid(signature, rawBody)) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "INVALID_SIGNATURE",
                            "message", "Webhook signature is invalid"
                    ));
        }

        try {
            PaymentWebhookRequest request = objectMapper.readValue(
                    rawBody,
                    PaymentWebhookRequest.class
            );

            var violations = validator.validate(request);

            if (!violations.isEmpty()) {
                String message = violations.stream()
                        .map(ConstraintViolation::getMessage)
                        .findFirst()
                        .orElse("Invalid webhook payload");

                return ResponseEntity
                        .badRequest()
                        .body(Map.of(
                                "error", "INVALID_PAYLOAD",
                                "message", message
                        ));
            }

            boolean processed = webhookService.process(request);

            return ResponseEntity.ok(Map.of(
                    "received", true,
                    "processed", processed
            ));

        } catch (Exception exception) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of(
                            "error", "INVALID_WEBHOOK",
                            "message", "Webhook payload could not be processed"
                    ));
        }
    }
}
