package io.github.imsantidev.mypockets.support;

import java.math.BigDecimal;

import tools.jackson.databind.JsonNode;

public record ApiResponse(int status, String body, JsonNode json) {

    public String text(String field) {
        return json.path(field).asString();
    }

    public String message() {
        return text("message");
    }

    public BigDecimal decimal(String field) {
        return json.get(field).decimalValue();
    }

    public ApiResponse expect(int expectedStatus) {
        if (status != expectedStatus) {
            throw new AssertionError("Expected status " + expectedStatus + " but was " + status + ": " + body);
        }
        return this;
    }
}
