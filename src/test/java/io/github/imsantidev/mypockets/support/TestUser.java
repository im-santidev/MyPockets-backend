package io.github.imsantidev.mypockets.support;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registered user with an open session.
 */
public record TestUser(IntegrationTest api, String email, String token, String refreshToken) {

    public ApiResponse get(String url, String... headers) {
        return api.get(url, token, headers);
    }

    public ApiResponse post(String url, Object body, String... headers) {
        return api.call("POST", url, token, body, headers);
    }

    public ApiResponse put(String url, Object body, String... headers) {
        return api.call("PUT", url, token, body, headers);
    }

    public ApiResponse setActive(String url, boolean active) {
        return api.call("PATCH", url + "/status", token, Map.of("active", active));
    }

    public ApiResponse createAccount(String name, String type, String currency, String initialBalance) {
        return post("/accounts", accountBody(name, type, currency, initialBalance));
    }

    public String account(String name, String type, String currency, String initialBalance) {
        return createAccount(name, type, currency, initialBalance).expect(201).text("oid");
    }

    public ApiResponse category(String name, String... subcategories) {
        return post("/categories", Map.of("name", name, "subcategories", List.of(subcategories))).expect(201);
    }

    /**
     * Creates a category with one subcategory and returns the {@code oid} of the subcategory.
     */
    public String subcategory(String categoryName) {
        return category(categoryName, "Detail").json().get("subcategories").get(0).get("oid").asString();
    }

    public String transaction(String type, String source, String destination, String subcategory, String amount,
            String date) {
        return post("/transactions", body(type, source, destination, subcategory, amount, null, date))
                .expect(201).text("oid");
    }

    public static Map<String, Object> accountBody(String name, String type, String currency, String balance) {
        return Map.of("name", name, "type", type, "currency", currency, "initialBalance",
                new java.math.BigDecimal(balance));
    }

    /**
     * Builds the body of a transaction, leaving out the {@code null} values.
     */
    public static Map<String, Object> body(String type, String source, String destination, String subcategory,
            String amount, String destinationAmount, String date) {
        Map<String, Object> body = new HashMap<>();
        body.put("type", type);
        body.put("sourceAccountOid", source);
        body.put("destinationAccountOid", destination);
        body.put("subcategoryOid", subcategory);
        body.put("amount", amount);
        body.put("destinationAmount", destinationAmount);
        body.put("date", date);
        body.values().removeIf(java.util.Objects::isNull);
        return body;
    }
}
