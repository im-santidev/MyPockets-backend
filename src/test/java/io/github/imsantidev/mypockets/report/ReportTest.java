package io.github.imsantidev.mypockets.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.imsantidev.mypockets.support.IntegrationTest;
import io.github.imsantidev.mypockets.support.TestUser;
import tools.jackson.databind.JsonNode;

class ReportTest extends IntegrationTest {

    private TestUser user;
    private String subcategory;

    @BeforeEach
    void createData() {
        user = newUser();
        subcategory = user.subcategory("Main");
    }

    private JsonNode summary(String from, String to, String currency) {
        return currency(user.get("/reports/summary?from=" + from + "&to=" + to).expect(200).json(), currency);
    }

    private static JsonNode currency(JsonNode report, String currency) {
        return report.get("currencies").valueStream()
                .filter(item -> item.get("currency").asString().equals(currency)).findFirst().orElseThrow();
    }

    private static void assertAmount(JsonNode node, String field, String expected) {
        assertAmount(field, node.get(field), expected == null ? null : new BigDecimal(expected));
    }

    private static void assertAmount(String description, JsonNode actual, BigDecimal expected) {
        if (expected == null) {
            assertThat(actual.isNull()).as(description + " is null, but was " + actual).isTrue();
        } else {
            assertThat(actual.isNull()).as(description + " is not null").isFalse();
            assertThat(actual.decimalValue()).as(description).isEqualByComparingTo(expected);
        }
    }

    @Test
    void onlyCreditCardsWithNegativeBalanceAreDebt() {
        user.account("Bank", "BANK", "COP", "1000");
        user.account("Overdrawn", "BANK", "COP", "-300");
        user.account("Card", "CREDIT_CARD", "COP", "-500");
        user.account("Card in favor", "CREDIT_CARD", "COP", "50");
        String archived = user.account("Archived", "CASH", "COP", "20");
        user.setActive("/accounts/" + archived, false).expect(200);
        user.account("Dollars", "BANK", "USD", "5");

        JsonNode pesos = summary("2025-01-01", "2025-01-31", "COP");
        assertAmount(pesos, "debt", "500");
        assertAmount(pesos, "available", "770");
        assertAmount(pesos, "netWorth", "270");
        assertAmount(pesos, "monthsCovered", null);
        assertAmount(pesos, "savingsRate", null);
        assertAmount(pesos, "incomeChange", null);
        assertAmount(summary("2025-01-01", "2025-01-31", "USD"), "netWorth", "5");
    }

    @Test
    void refundGreaterThanTheExpenseMakesItNegative() {
        String bank = user.account("Bank", "BANK", "COP", "0");
        String other = user.subcategory("Other");
        user.transaction("INCOME", null, bank, subcategory, "100", "2025-03-01");
        user.transaction("EXPENSE", bank, null, subcategory, "30", "2025-03-05");
        user.transaction("REFUND", null, bank, subcategory, "50", "2025-03-31");
        JsonNode march = summary("2025-03-01", "2025-03-31", "COP");
        assertAmount(march, "income", "100");
        assertAmount(march, "expense", "-20");
        assertAmount(march, "savings", "120");
        assertAmount(march, "savingsRate", "120");
        assertAmount(march, "monthsCovered", null);

        user.transaction("EXPENSE", bank, null, other, "120", "2025-03-06");
        JsonNode categories = currency(user.get("/reports/categories?from=2025-03-01&to=2025-03-31").json(), "COP");
        assertAmount(categories, "total", "100");
        assertAmount(categories.get("categories").get(0), "percentage", "120");
        assertAmount(categories.get("categories").get(1), "percentage", "-20");
    }

    @Test
    void monthsCoveredIgnoresMonthsWithoutExpenses() {
        String bank = user.account("Bank", "BANK", "COP", "1000");
        user.transaction("EXPENSE", bank, null, subcategory, "100", "2024-02-29");
        user.transaction("EXPENSE", bank, null, subcategory, "300", "2023-12-01");
        user.transaction("EXPENSE", bank, null, subcategory, "999", "2023-11-30");
        // At the end of February: December and February count, January does not, November is too old
        assertAmount(summary("2024-02-01", "2024-02-29", "COP"), "available", "-399");
        assertAmount(summary("2024-02-01", "2024-02-29", "COP"), "monthsCovered", "0");
        user.transaction("INCOME", null, bank, subcategory, "1000", "2024-01-15");
        assertAmount(summary("2024-02-01", "2024-02-29", "COP"), "monthsCovered", "3.0");
        // February is not complete on the 28th of a leap year: only December and November count
        assertAmount(summary("2024-02-01", "2024-02-28", "COP"), "monthsCovered", "1.1");
    }

    @Test
    void emptyUserHasEmptyReports() {
        for (String url : List.of("/reports/summary", "/reports/categories", "/reports/monthly")) {
            assertThat(user.get(url).expect(200).json().get("currencies").isEmpty()).isTrue();
        }
    }

    @Test
    void futureMonthsAreNullAndTheFutureEndIsToday() {
        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/Bogota"));
        user.account("Bank", "BANK", "COP", "10");
        JsonNode months = currency(user.get("/reports/monthly").json(), "COP").get("months");
        assertThat(months.size()).isEqualTo(12);
        for (int month = 1; month <= 12; month++) {
            assertThat(months.get(month - 1).get("netWorth").isNull()).isEqualTo(month > today.getMonthValue());
        }
        assertThat(user.get("/reports/summary?to=9999-12-31").text("to")).isEqualTo(today.toString());
    }

    private record Account(String oid, String type, String currency, BigDecimal initialBalance) {
    }

    private record Movement(String type, Account source, Account destination, BigDecimal amount, BigDecimal received,
            LocalDate date, String subcategory) {

        String currency() {
            return (source != null ? source : destination).currency();
        }

        BigDecimal effectOn(Account account) {
            BigDecimal effect = BigDecimal.ZERO;
            if (source == account) {
                effect = effect.subtract(amount);
            }
            if (destination == account) {
                effect = effect.add(received != null ? received : amount);
            }
            return effect;
        }
    }

    private final List<Account> accounts = new ArrayList<>();
    private final List<Movement> movements = new ArrayList<>();

    private BigDecimal balance(Account account, LocalDate date) {
        return movements.stream().filter(movement -> !movement.date().isAfter(date))
                .map(movement -> movement.effectOn(account)).reduce(account.initialBalance(), BigDecimal::add);
    }

    private BigDecimal netWorth(String currency, LocalDate date) {
        return accounts.stream().filter(account -> account.currency().equals(currency))
                .map(account -> balance(account, date)).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal total(String type, String currency, LocalDate from, LocalDate to, Predicate<Movement> filter) {
        return movements.stream()
                .filter(movement -> movement.type().equals(type) && movement.currency().equals(currency)
                        && !movement.date().isBefore(from) && !movement.date().isAfter(to))
                .filter(filter).map(Movement::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal expense(String currency, LocalDate from, LocalDate to, Predicate<Movement> filter) {
        return total("EXPENSE", currency, from, to, filter).subtract(total("REFUND", currency, from, to, filter));
    }

    private static BigDecimal percentage(BigDecimal part, BigDecimal whole) {
        return whole.signum() <= 0 ? null
                : part.multiply(BigDecimal.valueOf(100)).divide(whole, 1, RoundingMode.HALF_UP);
    }

    /**
     * Compares every report and the balances with a small model written from the rules, using random but
     * repeatable movements.
     */
    @Test
    void reportsMatchTheRulesAndEachOther() {
        Random random = new Random(20261230);
        String[] types = { "BANK", "CREDIT_CARD", "CASH", "CREDIT_CARD", "BANK", "BANK" };
        String[] currencies = { "COP", "COP", "COP", "USD", "USD", "EUR" };
        for (int i = 0; i < types.length; i++) {
            BigDecimal initial = BigDecimal.valueOf(types[i].equals("CASH") ? 5000 : random.nextInt(-90000, 90000), 2);
            accounts.add(new Account(user.account("Account " + i, types[i], currencies[i], initial.toString()),
                    types[i], currencies[i], initial));
        }
        List<String> subcategories = new ArrayList<>(List.of(subcategory, user.subcategory("Second")));
        user.category("Third", "A", "B").json().get("subcategories")
                .forEach(item -> subcategories.add(item.get("oid").asString()));
        LocalDate start = LocalDate.of(2023, 11, 1);
        for (int i = 0; i < 250; i++) {
            addRandomMovement(random, subcategories, start.plusDays(random.nextInt(520)));
        }
        user.setActive("/accounts/" + accounts.get(1).oid(), false).expect(200);

        String[][] periods = { { "2024-02-01", "2024-02-29" }, { "2024-02-01", "2024-02-28" },
                { "2024-03-01", "2024-03-31" }, { "2024-01-01", "2024-12-31" }, { "2024-12-20", "2025-01-10" },
                { "2025-01-01", "2025-02-28" }, { "2023-10-01", "2023-10-31" }, { "2024-05-07", "2024-05-07" },
                { "2024-03-01", "2024-03-30" }, { "2024-10-01", "2024-11-15" } };
        for (String[] period : periods) {
            checkSummary(LocalDate.parse(period[0]), LocalDate.parse(period[1]));
            checkCategories(LocalDate.parse(period[0]), LocalDate.parse(period[1]));
        }
        for (int year = 2022; year <= 2025; year++) {
            checkMonthly(year);
        }
    }

    private void addRandomMovement(Random random, List<String> subcategories, LocalDate date) {
        String type = List.of("INCOME", "EXPENSE", "EXPENSE", "TRANSFER", "REFUND").get(random.nextInt(5));
        Account source = accounts.get(random.nextInt(accounts.size()));
        Account destination = accounts.get(random.nextInt(accounts.size()));
        while (destination == source) {
            destination = accounts.get(random.nextInt(accounts.size()));
        }
        boolean transfer = type.equals("TRANSFER");
        source = type.equals("INCOME") || type.equals("REFUND") ? null : source;
        destination = type.equals("EXPENSE") ? null : destination;
        BigDecimal amount = BigDecimal.valueOf(random.nextInt(1, 100000), 2);
        BigDecimal received = transfer && !source.currency().equals(destination.currency())
                ? BigDecimal.valueOf(random.nextInt(1, 100000), 2) : null;
        String sub = transfer ? null : subcategories.get(random.nextInt(subcategories.size()));
        String oid = user.post("/transactions", TestUser.body(type, source == null ? null : source.oid(),
                destination == null ? null : destination.oid(), sub, amount.toString(),
                received == null ? null : received.toString(), date.toString())).expect(201).text("oid");
        if (random.nextInt(10) == 0) {
            user.setActive("/transactions/" + oid, false).expect(200);
        } else {
            movements.add(new Movement(type, source, destination, amount, received, date, sub));
        }
    }

    private void checkSummary(LocalDate from, LocalDate to) {
        JsonNode report = user.get("/reports/summary?from=" + from + "&to=" + to).expect(200).json();
        LocalDate previousFrom = LocalDate.parse(report.get("previousFrom").asString());
        LocalDate previousTo = LocalDate.parse(report.get("previousTo").asString());
        JsonNode balances = user.get("/balances?date=" + to).expect(200).json();
        assertThat(balances.size()).isEqualTo(accounts.size());
        for (JsonNode item : balances) {
            Account account = accounts.stream()
                    .filter(a -> a.oid().equals(item.get("accountOid").asString())).findFirst().orElseThrow();
            assertAmount("balance at " + to, item.get("balance"), balance(account, to));
        }
        for (String code : List.of("COP", "USD", "EUR")) {
            String at = code + " " + from + ".." + to + " ";
            JsonNode actual = currency(report, code);
            BigDecimal debt = accounts.stream()
                    .filter(account -> account.currency().equals(code) && account.type().equals("CREDIT_CARD"))
                    .map(account -> balance(account, to).min(BigDecimal.ZERO).negate())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal available = netWorth(code, to).add(debt);
            BigDecimal income = total("INCOME", code, from, to, m -> true);
            BigDecimal expense = expense(code, from, to, m -> true);
            BigDecimal previousIncome = total("INCOME", code, previousFrom, previousTo, m -> true);
            BigDecimal previousExpense = expense(code, previousFrom, previousTo, m -> true);
            assertAmount(at + "debt", actual.get("debt"), debt);
            assertAmount(at + "available", actual.get("available"), available);
            assertAmount(at + "netWorth", actual.get("netWorth"), netWorth(code, to));
            assertAmount(at + "income", actual.get("income"), income);
            assertAmount(at + "expense", actual.get("expense"), expense);
            assertAmount(at + "savings", actual.get("savings"), income.subtract(expense));
            assertAmount(at + "savingsRate", actual.get("savingsRate"), percentage(income.subtract(expense), income));
            assertAmount(at + "previousIncome", actual.get("previousIncome"), previousIncome);
            assertAmount(at + "previousExpense", actual.get("previousExpense"), previousExpense);
            assertAmount(at + "incomeChange", actual.get("incomeChange"),
                    percentage(income.subtract(previousIncome), previousIncome));
            assertAmount(at + "expenseChange", actual.get("expenseChange"),
                    percentage(expense.subtract(previousExpense), previousExpense));
            assertAmount(at + "monthsCovered", actual.get("monthsCovered"), monthsCovered(code, to, available));
        }
    }

    private BigDecimal monthsCovered(String currency, LocalDate to, BigDecimal available) {
        YearMonth last = to.plusDays(1).getDayOfMonth() == 1 ? YearMonth.from(to) : YearMonth.from(to).minusMonths(1);
        List<BigDecimal> expenses = List.of(last, last.minusMonths(1), last.minusMonths(2)).stream()
                .map(month -> expense(currency, month.atDay(1), month.atEndOfMonth(), m -> true))
                .filter(value -> value.signum() > 0).toList();
        if (expenses.isEmpty()) {
            return null;
        }
        BigDecimal average = expenses.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(expenses.size()), 2, RoundingMode.HALF_UP);
        return available.max(BigDecimal.ZERO).divide(average, 1, RoundingMode.HALF_UP);
    }

    private void checkCategories(LocalDate from, LocalDate to) {
        for (String type : List.of("EXPENSE", "INCOME")) {
            JsonNode report = user.get("/reports/categories?type=" + type + "&from=" + from + "&to=" + to)
                    .expect(200).json();
            for (JsonNode currency : report.get("currencies")) {
                String code = currency.get("currency").asString();
                BigDecimal expectedTotal = categoryTotal(type, code, from, to, m -> true);
                assertAmount("category total", currency.get("total"), expectedTotal);
                BigDecimal categorySum = BigDecimal.ZERO;
                for (JsonNode category : currency.get("categories")) {
                    categorySum = categorySum.add(category.get("total").decimalValue());
                    BigDecimal subcategorySum = BigDecimal.ZERO;
                    for (JsonNode item : category.get("subcategories")) {
                        BigDecimal expected = categoryTotal(type, code, from, to,
                                m -> item.get("oid").asString().equals(m.subcategory()));
                        assertAmount("subcategory total", item.get("total"), expected);
                        assertAmount("percentage", item.get("percentage"), percentage(expected, expectedTotal));
                        subcategorySum = subcategorySum.add(expected);
                    }
                    assertAmount("sum of subcategories", category.get("total"), subcategorySum);
                }
                assertThat(categorySum).isEqualByComparingTo(expectedTotal);
            }
        }
    }

    private BigDecimal categoryTotal(String type, String currency, LocalDate from, LocalDate to,
            Predicate<Movement> filter) {
        return type.equals("INCOME") ? total("INCOME", currency, from, to, filter)
                : expense(currency, from, to, filter);
    }

    private void checkMonthly(int year) {
        JsonNode report = user.get("/reports/monthly?year=" + year).expect(200).json();
        for (String code : List.of("COP", "USD", "EUR")) {
            JsonNode actual = currency(report, code);
            assertAmount("opening " + year, actual.get("openingNetWorth"), netWorth(code, LocalDate.of(year - 1, 12, 31)));
            assertAmount("income " + year, actual.get("income"),
                    total("INCOME", code, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), m -> true));
            for (int month = 1; month <= 12; month++) {
                YearMonth yearMonth = YearMonth.of(year, month);
                JsonNode item = actual.get("months").get(month - 1);
                assertAmount(code + yearMonth + " expense", item.get("expense"),
                        expense(code, yearMonth.atDay(1), yearMonth.atEndOfMonth(), m -> true));
                assertAmount(code + yearMonth + " netWorth", item.get("netWorth"),
                        netWorth(code, yearMonth.atEndOfMonth()));
            }
        }
    }

    @Test
    void previousPeriodOfAFreeRangeHasTheSameLength() {
        JsonNode report = user.get("/reports/summary?from=2025-01-10&to=2025-02-20").expect(200).json();
        LocalDate from = LocalDate.parse(report.get("previousFrom").asString());
        LocalDate to = LocalDate.parse(report.get("previousTo").asString());
        assertThat(to).isEqualTo("2025-01-09");
        assertThat(ChronoUnit.DAYS.between(from, to))
                .isEqualTo(ChronoUnit.DAYS.between(LocalDate.of(2025, 1, 10), LocalDate.of(2025, 2, 20)));
    }
}
