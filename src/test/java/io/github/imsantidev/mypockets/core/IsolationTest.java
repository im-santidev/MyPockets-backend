package io.github.imsantidev.mypockets.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.imsantidev.mypockets.support.ApiResponse;
import io.github.imsantidev.mypockets.support.IntegrationTest;
import io.github.imsantidev.mypockets.support.TestUser;

/**
 * User B tries every endpoint with every {@code oid} of user A.
 */
class IsolationTest extends IntegrationTest {

    private static final String DAY = "2025-05-05";

    @Test
    void anotherUserNeverSeesOrChangesTheData() {
        TestUser a = newUser();
        TestUser b = newUser();
        String accountA = a.account("Of A", "BANK", "COP", "100");
        String accountA2 = a.account("Of A 2", "BANK", "COP", "0");
        ApiResponse categoryA = a.category("Category of A", "One", "Two");
        String categoryUrl = "/categories/" + categoryA.text("oid");
        String subA = categoryA.json().get("subcategories").get(0).get("oid").asString();
        String transactionA = a.transaction("EXPENSE", accountA, null, subA, "30", DAY);
        String accountB = b.account("Of B", "BANK", "COP", "7");
        String subB = b.subcategory("Category of B");
        String transactionB = b.transaction("EXPENSE", accountB, null, subB, "1", DAY);
        Map<String, Object> ownBody = TestUser.body("EXPENSE", accountB, null, subB, "5", null, DAY);

        b.get("/accounts/" + accountA).expect(404);
        b.put("/accounts/" + accountA, Map.of("name", "x", "initialBalance", 0)).expect(404);
        b.setActive("/accounts/" + accountA, false).expect(404);
        b.get(categoryUrl).expect(404);
        b.put(categoryUrl, Map.of("name", "x")).expect(404);
        b.setActive(categoryUrl, false).expect(404);
        b.post(categoryUrl + "/subcategories", Map.of("name", "x")).expect(404);
        b.put(categoryUrl + "/subcategories/" + subA, Map.of("name", "x")).expect(404);
        b.setActive(categoryUrl + "/subcategories/" + subA, false).expect(404);
        b.get("/transactions/" + transactionA).expect(404);
        b.put("/transactions/" + transactionA, ownBody).expect(404);
        b.setActive("/transactions/" + transactionA, false).expect(404);

        // Subcategory of A through a category of B
        String ownCategory = b.get("/categories").json().get(0).get("oid").asString();
        b.put("/categories/" + ownCategory + "/subcategories/" + subA, Map.of("name", "x")).expect(404);

        for (Map<String, Object> body : List.of(
                TestUser.body("EXPENSE", accountA, null, subB, "5", null, DAY),
                TestUser.body("EXPENSE", accountB, null, subA, "5", null, DAY),
                TestUser.body("INCOME", null, accountA, subB, "5", null, DAY),
                TestUser.body("REFUND", null, accountA, subB, "5", null, DAY),
                TestUser.body("TRANSFER", accountA, accountB, null, "5", null, DAY),
                TestUser.body("TRANSFER", accountB, accountA, null, "5", null, DAY),
                TestUser.body("TRANSFER", accountA, accountA2, null, "5", null, DAY))) {
            b.post("/transactions", body).expect(404);
            b.put("/transactions/" + transactionB, body).expect(404);
        }

        for (String filter : List.of("accountOid=" + accountA, "subcategoryOid=" + subA,
                "categoryOid=" + categoryA.text("oid"))) {
            assertThat(b.get("/transactions?" + filter).expect(200).json().get("totalElements").asInt()).isZero();
        }
        for (String url : List.of("/accounts", "/accounts?active=false", "/categories", "/transactions", "/balances",
                "/reports/summary?from=2025-05-01&to=2025-05-31", "/reports/monthly?year=2025",
                "/reports/categories?from=2025-05-01&to=2025-05-31")) {
            assertThat(b.get(url).expect(200).body()).doesNotContain(accountA, subA, transactionA, "of A", "Of A");
        }
        ApiResponse balances = a.get("/balances").expect(200);
        assertThat(balances.json().get(0).get("balance").decimalValue()).isEqualByComparingTo("70");
    }

    @Test
    void everyPrivateEndpointNeedsAToken() {
        String oid = "00000000-0000-7000-8000-000000000000";
        for (String url : List.of("/accounts", "/accounts/" + oid, "/categories", "/categories/" + oid, "/transactions",
                "/transactions/" + oid, "/balances", "/reports/summary", "/reports/categories", "/reports/monthly",
                "/auth/me", "/users", "/unknown")) {
            get(url, null).expect(401);
        }
        for (String url : List.of("/accounts", "/categories", "/transactions", "/auth/logout")) {
            call("POST", url, null, "{}").expect(401);
        }
    }
}
