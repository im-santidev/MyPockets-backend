package io.github.imsantidev.mypockets.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import io.github.imsantidev.mypockets.support.ApiResponse;
import io.github.imsantidev.mypockets.support.IntegrationTest;
import io.github.imsantidev.mypockets.support.TestUser;

/**
 * Wrong data sent by the client is a 4xx, never a 500.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UnusualInputTest extends IntegrationTest {

    private static final String NUL = "\\u0000";

    private TestUser user;
    private String account;
    private String category;
    private String subcategory;

    @BeforeAll
    void createData() {
        user = newUser();
        account = user.account("Main", "BANK", "COP", "0");
        ApiResponse created = user.category("Main", "Detail");
        category = created.text("oid");
        subcategory = created.json().get("subcategories").get(0).get("oid").asString();
    }

    private static void assertClientError(ApiResponse response) {
        assertThat(response.status()).as("status of %s", response.body()).isBetween(400, 499);
    }

    private String transactionBody(String amount, String description) {
        return """
                {"type":"EXPENSE","sourceAccountOid":"%s","subcategoryOid":"%s","amount":%s,"date":"2025-01-01",\
                "description":"%s"}""".formatted(account, subcategory, amount, description);
    }

    @Test
    void nullCharacterInLoginEmail() {
        assertClientError(call("POST", "/auth/login", null, "{\"email\":\"a" + NUL + "b\",\"password\":\"x\"}"));
    }

    @Test
    void nullCharacterInRegistration() {
        assertClientError(call("POST", "/auth/register", null, "{\"firstName\":\"a" + NUL
                + "b\",\"lastName\":\"b\",\"email\":\"" + newEmail() + "\",\"password\":\"" + PASSWORD + "\"}"));
    }

    @Test
    void nullCharacterInAccountName() {
        assertClientError(user.post("/accounts",
                "{\"name\":\"a" + NUL + "b\",\"type\":\"BANK\",\"currency\":\"COP\",\"initialBalance\":0}"));
    }

    @Test
    void nullCharacterInCategoryName() {
        assertClientError(user.post("/categories", "{\"name\":\"a" + NUL + "b\",\"subcategories\":[\"x\"]}"));
    }

    @Test
    void nullCharacterInSubcategoryName() {
        assertClientError(user.post("/categories/" + category + "/subcategories", "{\"name\":\"a" + NUL + "b\"}"));
    }

    @Test
    void nullCharacterInDescription() {
        assertClientError(user.post("/transactions", transactionBody("1", "a" + NUL + "b")));
    }

    @Test
    void amountWithHugeExponent() {
        assertClientError(user.post("/transactions", transactionBody("1e2147483647", "x")));
    }

    @Test
    void initialBalanceWithHugeExponent() {
        assertClientError(user.post("/accounts",
                "{\"name\":\"Huge\",\"type\":\"BANK\",\"currency\":\"COP\",\"initialBalance\":1e2147483647}"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "\"0\"" })
    void numbersAreNotAcceptedAsEnumValues(String type) {
        user.post("/accounts", "{\"name\":\"Enum\",\"type\":" + type
                + ",\"currency\":\"COP\",\"initialBalance\":0}").expect(400);
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "-1", "0.001", "1.000", "1e17", "1e400", "\"abc\"", "null", "true", "[]", "NaN" })
    void invalidAmounts(String amount) {
        assertClientError(user.post("/transactions", transactionBody(amount, "x")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/transactions?from=%2B999999999-12-31", "/transactions?from=-999999999-01-01",
            "/transactions?to=%2B999999999-12-31", "/balances?date=%2B999999999-12-31",
            "/balances?date=-999999999-01-01" })
    void datesOutsideTheRangeOfPostgres(String url) {
        assertThat(user.get(url).status()).isLessThan(500);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/reports/summary?from=-999999999-01-01", "/reports/summary?to=-999999999-01-01",
            "/reports/summary?from=2025-02-29", "/reports/summary?from=2025-02-02&to=2025-02-01",
            "/reports/categories?type=TRANSFER", "/reports/categories?from=1899-12-31&to=2025-01-01",
            "/reports/monthly?year=2147483647", "/reports/monthly?year=-1", "/reports/monthly?year=1899",
            "/reports/monthly?year=99999999999", "/transactions?type=x", "/transactions?accountOid=x",
            "/transactions?active=maybe", "/transactions?sort=unknown", "/balances?date=2025-13-01",
            "/accounts/not-a-uuid", "/accounts?active=maybe" })
    void invalidParameters(String url) {
        user.get(url).expect(400);
    }

    @Test
    void pageBeyondTheIntegerRange() {
        assertThat(user.get("/transactions?page=2147483647").status()).isLessThan(500);
    }

    @ParameterizedTest
    @ValueSource(strings = { "date;", "date'", "date%20x", "%00" })
    void sortWithForbiddenCharacters(String sort) {
        assertClientError(user.get("/transactions?sort=" + sort));
    }

    /**
     * Every Java object has a {@code class} property, so Spring Data accepts it. Only listed fields are allowed.
     */
    @ParameterizedTest
    @ValueSource(strings = { "class", "class.name", "user.passwordHash" })
    void sortByAPropertyThatIsNotAColumn(String sort) {
        user.get("/transactions?sort=" + sort).expect(400);
    }

    @ParameterizedTest
    @ValueSource(strings = { "{", "", "null", "[]", "\"x\"", "{} x", "{\"name\":{}}" })
    void malformedBodies(String body) {
        for (String url : List.of("/accounts", "/categories", "/transactions")) {
            assertClientError(user.post(url, body));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = { "Mars/Phobos", "GMT+25", "+19:00", "bogota", "America/Bogota,UTC" })
    void invalidTimeZones(String zone) {
        for (String url : List.of("/balances", "/reports/summary", "/reports/categories", "/reports/monthly")) {
            user.get(url, "Time-Zone", zone).expect(400);
        }
        user.post("/transactions", transactionBody("1", "x"), "Time-Zone", zone).expect(400);
    }

    @Test
    void unicodeSurvivesARoundTrip() {
        String text = "Café 😀 العربية 日本 'x' \"y\" <b> %s ${z}";
        String oid = user.post("/transactions", Map.of("type", "EXPENSE", "sourceAccountOid", account,
                "subcategoryOid", subcategory, "amount", 1, "date", "2025-01-01", "description", text))
                .expect(201).text("oid");
        assertThat(user.get("/transactions/" + oid).text("description")).isEqualTo(text);
        user.post("/transactions", transactionBody("1", "x".repeat(255))).expect(201);
        user.post("/transactions", transactionBody("1", "x".repeat(256))).expect(400);
        user.post("/accounts", TestUser.accountBody("x".repeat(3_000_000), "BANK", "COP", "0")).expect(400);
    }

    @Test
    void errorsAreTranslatedAndHideInternalDetails() {
        ApiResponse spanish = user.post("/accounts", "{}").expect(400);
        ApiResponse english = user.post("/accounts", "{}", "Accept-Language", "en").expect(400);
        assertThat(spanish.message()).isEqualTo("Hay campos inválidos en la solicitud");
        assertThat(spanish.json().get("details").get("name").asString()).isEqualTo("no debe estar vacío");
        assertThat(english.message()).isEqualTo("The request contains invalid fields");
        assertThat(english.json().get("details").get("name").asString()).isEqualTo("must not be blank");
        assertThat(user.get("/transactions?sort=unknown").body())
                .doesNotContainIgnoringCase("exception").doesNotContain("Entity", "unknown");
        assertThat(get("/accounts", null, "Accept-Language", "en").message()).isEqualTo("You must log in to continue");
    }

    /**
     * {@code I18nConfig} says that unsupported languages use Spanish. HTTP clients such as the one of Node
     * send {@code *} by default.
     */
    @ParameterizedTest
    @ValueSource(strings = { "*", "fr" })
    void unsupportedLanguageUsesSpanishInTheWholeResponse(String language) {
        ApiResponse response = user.post("/accounts", "{}", "Accept-Language", language).expect(400);
        assertThat(response.message()).isEqualTo("Hay campos inválidos en la solicitud");
        assertThat(response.json().get("details").get("name").asString()).isEqualTo("no debe estar vacío");
    }
}
