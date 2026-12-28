package com.insuretech.claims.experience;

import tools.jackson.databind.JsonNode;

public record VendorMessageRequest(String recipient, String template, JsonNode payload) {
}
