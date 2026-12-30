package io.github.imsantidev.mypockets.transaction;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import io.github.imsantidev.mypockets.support.ApiResponse;
import io.github.imsantidev.mypockets.support.IntegrationTest;
import io.github.imsantidev.mypockets.support.TestUser;

class TransactionTest extends IntegrationTest {

    private static final String DAY = "2025-06-15";

    private TestUser user;
    private String bank;
    private String cash;
    private String dollars;
    private String subcategory;

    @BeforeEach
    void createData() {
        user = newUser();
        bank = user.account("Bank", "BANK", "COP", "100");
        cash = user.account("Cash", "CASH", "COP", "0");
        dollars = user.account("Dollars", "BANK", "USD", "0");
        subcategory = user.subcategory("Main");
    }

    private void assertBalance(String account, String expected) {
        var balance = user.get("/balances").expect(200).json().valueStream()
                .filter(item -> item.get("accountOid").asString().equals(account)).findFirst().orElseThrow();
        assertThat(balance.get("balance").decimalValue()).isEqualByComparingTo(expected);
    }

    /**
     * Tries every combination of optional fields, both to create and to edit.
     */
    @ParameterizedTest
    @ValueSource(strings = { "INCOME", "EXPENSE", "TRANSFER", "REFUND" })
    void onlyTheFieldsOfEachTypeAreAccepted(String type) {
        String existing = user.transaction("EXPENSE", bank, null, subcategory, "1", DAY);
        for (int mask = 0; mask < 32; mask++) {
            boolean source = (mask & 1) != 0;
            boolean destination = (mask & 2) != 0;
            boolean withSubcategory = (mask & 4) != 0;
            boolean received = (mask & 8) != 0;
            boolean otherCurrency = (mask & 16) != 0;
            boolean valid = switch (type) {
                case "INCOME", "REFUND" -> !source && destination && withSubcategory && !received;
                case "EXPENSE" -> source && !destination && withSubcategory && !received;
                default -> source && destination && !withSubcategory && received == otherCurrency;
            };
            Map<String, Object> body = TestUser.body(type, source ? bank : null,
                    destination ? (otherCurrency ? dollars : cash) : null, withSubcategory ? subcategory : null,
                    "10", received ? "2" : null, DAY);
            assertThat(user.post("/transactions", body).status()).as("create %s", body).isEqualTo(valid ? 201 : 400);
            assertThat(user.put("/transactions/" + existing, body).status()).as("edit %s", body)
                    .isEqualTo(valid ? 200 : 400);
        }
    }

    @Test
    void balanceFollowsEveryEditVoidAndRestore() {
        String oid = user.transaction("EXPENSE", bank, null, subcategory, "30", DAY);
        String url = "/transactions/" + oid;
        assertBalance(bank, "70");
        user.put(url, TestUser.body("INCOME", null, bank, subcategory, "30", null, DAY)).expect(200);
        assertBalance(bank, "130");
        user.put(url, TestUser.body("TRANSFER", bank, dollars, null, "40", "0.01", DAY)).expect(200);
        assertBalance(bank, "60");
        assertBalance(dollars, "0.01");
        ApiResponse transfer = user.put(url, TestUser.body("TRANSFER", bank, cash, null, "40.55", null, DAY)).expect(200);
        assertThat(transfer.json().get("destinationAmount").isNull()).isTrue();
        assertBalance(bank, "59.45");
        assertBalance(cash, "40.55");
        assertBalance(dollars, "0");
        user.setActive(url, false).expect(200);
        user.setActive(url, false).expect(200);
        assertBalance(bank, "100");
        assertBalance(cash, "0");
        user.setActive(url, true).expect(200);
        user.put(url, TestUser.body("REFUND", null, cash, subcategory, "5", null, DAY)).expect(200);
        assertBalance(bank, "100");
        assertBalance(cash, "5");
        user.put(url, TestUser.body("EXPENSE", cash, null, subcategory, "8", null, DAY)).expect(200);
        assertBalance(cash, "-8");
    }

    @Test
    void archivedAccountsAndSubcategoriesOnlyKeepTheirOwnTransactions() {
        String old = user.transaction("EXPENSE", bank, null, subcategory, "1", DAY);
        String other = user.transaction("EXPENSE", cash, null, subcategory, "1", DAY);
        user.setActive("/accounts/" + bank, false).expect(200);
        Map<String, Object> inBank = TestUser.body("EXPENSE", bank, null, subcategory, "2", null, DAY);
        user.post("/transactions", inBank).expect(409);
        user.post("/transactions", TestUser.body("TRANSFER", cash, bank, null, "2", null, DAY)).expect(409);
        user.put("/transactions/" + other, inBank).expect(409);
        user.put("/transactions/" + old, inBank).expect(200);
        assertBalance(bank, "98");
    }

    @Test
    void amountLimits() {
        for (String amount : List.of("0.01", "99999999999999999.99")) {
            String oid = user.transaction("INCOME", null, dollars, subcategory, amount, DAY);
            assertThat(user.get("/transactions/" + oid).decimal("amount")).isEqualByComparingTo(amount);
        }
        user.transaction("INCOME", null, dollars, subcategory, "99999999999999999.99", DAY);
        assertBalance(dollars, "199999999999999999.99");
    }

    /**
     * Includes days without midnight in Bogota (1992) and Sao Paulo (2018), which break conversions through
     * the zone of the server.
     */
    @ParameterizedTest
    @ValueSource(strings = { "1900-01-01", "1914-11-23", "1992-05-03", "2018-11-04", "2024-02-29", "2025-12-31" })
    void dateIsNeverShifted(String date) {
        String oid = user.transaction("EXPENSE", bank, null, subcategory, "1", date);
        assertThat(user.get("/transactions/" + oid).text("date")).isEqualTo(date);
        assertThat(jdbc.queryForObject("select date::text from transactions where oid = ?::uuid", String.class, oid))
                .isEqualTo(date);
        assertThat(user.get("/transactions?from=" + date + "&to=" + date).json().get("totalElements").asInt()).isOne();
        LocalDate day = LocalDate.parse(date);
        assertThat(user.get("/transactions?to=" + day.minusDays(1)).json().get("totalElements").asInt()).isZero();
        assertThat(user.get("/transactions?from=" + day.plusDays(1)).json().get("totalElements").asInt()).isZero();
    }

    /**
     * These zones are 25 hours apart, so they are always on different days.
     */
    @Test
    void todayDependsOnTheZoneOfTheUser() {
        String east = "Pacific/Kiritimati";
        String west = "Pacific/Pago_Pago";
        LocalDate todayEast = LocalDate.now(ZoneId.of(east));
        Map<String, Object> body = TestUser.body("EXPENSE", bank, null, subcategory, "10", null, todayEast.toString());
        user.post("/transactions", body, "Time-Zone", west).expect(400);
        String url = "/transactions/" + user.post("/transactions", body, "Time-Zone", east).expect(201).text("oid");
        user.put(url, body, "Time-Zone", west).expect(400);
        user.post("/transactions", TestUser.body("EXPENSE", bank, null, subcategory, "10", null,
                todayEast.plusDays(1).toString()), "Time-Zone", east).expect(400);

        assertThat(user.get("/balances", "Time-Zone", east).json().get(0).get("balance").decimalValue())
                .isEqualByComparingTo("90");
        assertThat(user.get("/balances", "Time-Zone", west).json().get(0).get("balance").decimalValue())
                .isEqualByComparingTo("100");
        assertThat(user.get("/reports/summary", "Time-Zone", east).text("to")).isEqualTo(todayEast.toString());
        assertThat(user.get("/reports/summary", "Time-Zone", west).text("to"))
                .isEqualTo(LocalDate.now(ZoneId.of(west)).toString());
        assertThat(user.get("/reports/monthly", "Time-Zone", west).json().get("year").asInt())
                .isEqualTo(LocalDate.now(ZoneId.of(west)).getYear());
    }

    @Test
    void pagesNeverRepeatOrLoseTransactions() {
        HashSet<String> created = new HashSet<>();
        for (int i = 0; i < 25; i++) {
            created.add(user.transaction("EXPENSE", bank, null, subcategory, "1", DAY));
        }
        created.add(user.post("/transactions", TestUser.body("TRANSFER", bank, cash, null, "1", null, DAY)).text("oid"));
        for (String sort : List.of("", "&sort=amount,asc", "&sort=type", "&sort=sourceAccount.name,desc",
                "&sort=destinationAccount.name", "&sort=subcategory.name", "&sort=subcategory.category.name",
                "&sort=description,asc")) {
            List<String> found = new ArrayList<>();
            for (int page = 0; page < 4; page++) {
                ApiResponse response = user.get("/transactions?size=7&page=" + page + sort).expect(200);
                assertThat(response.json().get("totalElements").asInt()).isEqualTo(26);
                assertThat(response.json().get("totalPages").asInt()).isEqualTo(4);
                response.json().get("content").forEach(item -> found.add(item.get("oid").asString()));
            }
            assertThat(found).as("order '%s'", sort).hasSize(26).containsExactlyInAnyOrderElementsOf(created);
        }
    }

    @Test
    void simultaneousEditAndVoidKeepBothChanges() throws Exception {
        for (int round = 0; round < 5; round++) {
            String url = "/transactions/" + user.transaction("EXPENSE", bank, null, subcategory, "1", DAY);
            List<Callable<ApiResponse>> tasks = List.of(
                    () -> user.put(url, TestUser.body("EXPENSE", bank, null, subcategory, "9", null, DAY)),
                    () -> user.setActive(url, false));
            simultaneously(tasks).forEach(response -> response.expect(200));
            ApiResponse result = user.get(url);
            assertThat(result.decimal("amount")).isEqualByComparingTo("9");
            assertThat(result.json().get("active").asBoolean()).isFalse();
        }
    }
}
