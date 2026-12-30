package io.github.imsantidev.mypockets.report.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class CashFlowTest {

    private static CashFlow of(String income, String expense) {
        return new CashFlow(new BigDecimal(income), new BigDecimal(expense));
    }

    @Test
    void savingsAndRate() {
        assertThat(of("1000.00", "250.00").savings()).isEqualByComparingTo("750");
        assertThat(of("1000.00", "250.00").savingsRate()).isEqualByComparingTo("75");
        assertThat(of("100.00", "150.00").savingsRate()).isEqualByComparingTo("-50");
    }

    @Test
    void refundsGreaterThanExpensesIncreaseTheSavings() {
        assertThat(of("100.00", "-20.00").savings()).isEqualByComparingTo("120");
        assertThat(of("100.00", "-20.00").savingsRate()).isEqualByComparingTo("120");
    }

    @Test
    void hasNoRateWithoutIncome() {
        assertThat(of("0.00", "10.00").savingsRate()).isNull();
        assertThat(CashFlow.ZERO.savingsRate()).isNull();
    }

    @Test
    void adds() {
        assertThat(of("1.10", "2.20").plus(of("3.30", "-4.40"))).isEqualTo(of("4.40", "-2.20"));
    }
}
