package com.insuretech.claims.handlers;

import com.insuretech.claims.exceptions.VendorRateLimitedException;
import com.insuretech.claims.exceptions.VendorRejectedException;
import com.insuretech.claims.exceptions.VendorUnavailableException;
import com.insuretech.claims.experience.VendorMessageRequest;
import com.insuretech.claims.experience.VendorMessageResponse;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
class HttpMessageVendor implements MessageVendor {
    private final RestClient client;
    private final JsonMapper json;

    HttpMessageVendor(JsonMapper json, @Value("${vendor.base-url}") String baseUrl,
                      @Value("${vendor.read-timeout}") Duration readTimeout) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(1))
                .build());
        factory.setReadTimeout(readTimeout);
        this.client = RestClient.builder().requestFactory(factory).baseUrl(baseUrl).build();
        this.json = json;
    }

    @Override
    public String send(String recipient, String template, String payloadJson, String idempotencyKey) {
        try {
            VendorMessageResponse accepted = client.post().uri("/messages")
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new VendorMessageRequest(recipient, template, json.readTree(payloadJson)))
                    .retrieve()
                    .body(VendorMessageResponse.class);
            if (accepted == null || accepted.messageId() == null) {
                throw new VendorUnavailableException("Vendor reply had no message id");
            }
            return accepted.messageId();
        } catch (HttpClientErrorException.TooManyRequests e) {
            throw new VendorRateLimitedException(retryAfter(e.getResponseHeaders()));
        } catch (HttpClientErrorException e) {
            throw new VendorRejectedException("Vendor rejected the request: " + e.getStatusCode().value());
        } catch (RestClientException e) {
            // The vendor's response body is not kept: it could echo personal data.
            throw new VendorUnavailableException("Vendor unavailable: " + e.getClass().getSimpleName());
        }
    }

    private static Duration retryAfter(HttpHeaders headers) {
        String value = headers == null ? null : headers.getFirst(HttpHeaders.RETRY_AFTER);
        return value != null && value.matches("\\d{1,5}") ? Duration.ofSeconds(Long.parseLong(value))
                : Duration.ofSeconds(1);
    }
}
