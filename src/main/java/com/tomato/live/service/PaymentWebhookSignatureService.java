
package com.tomato.live.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PaymentWebhookSignatureService {

    private final String secret;

    public PaymentWebhookSignatureService(
            @Value("${payment.webhook.secret}") String secret) {
        this.secret = secret;
    }

    public boolean isValid(String signatureHeader, String rawBody) {

        if (secret == null || secret.isBlank()
                || signatureHeader == null || rawBody == null) {
            return false;
        }

        try {
            String timestamp = null;
            String suppliedSignature = null;

            for (String part : signatureHeader.split(",")) {
                String[] pair = part.trim().split("=", 2);

                if (pair.length != 2) {
                    return false;
                }

                if ("t".equals(pair[0])) {
                    timestamp = pair[1];
                } else if ("v1".equals(pair[0])) {
                    suppliedSignature = pair[1];
                }
            }

            if (timestamp == null || suppliedSignature == null) {
                return false;
            }

            long timestampValue = Long.parseLong(timestamp);

            // Reject timestamps more than 5 minutes from current time.
            long currentTime = Instant.now().getEpochSecond();

            if (Math.abs(currentTime - timestampValue) > 300) {
                return false;
            }

            String signedPayload = timestamp + "." + rawBody;

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec key = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(key);

            byte[] expected = mac.doFinal(
                    signedPayload.getBytes(StandardCharsets.UTF_8)
            );

            byte[] supplied = HexFormat.of().parseHex(suppliedSignature);

            return MessageDigest.isEqual(expected, supplied);

        } catch (Exception exception) {
            return false;
        }
    }
}
