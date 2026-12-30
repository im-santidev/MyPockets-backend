package io.github.imsantidev.mypockets.report.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PercentageTest {

    @ParameterizedTest(name = "{0} of {1} = {2}")
    @CsvSource({ "50, 200, 25.0", "1, 3, 33.3", "2, 3, 66.7", "1, 2000, 0.1", "-1, 2000, -0.1", "1, 2001, 0.0",
            "-50, 100, -50.0", "300, 100, 300.0", "0, 100, 0.0", "5, 0, ", "5, -10, ", "0, 0, ",
            "99999999999999999.99, 0.01, 999999999999999999900.0" })
    void percentageOfWhole(BigDecimal part, BigDecimal whole, BigDecimal expected) {
        assertThat(Percentage.of(part, whole)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "from {0} to {1} = {2}")
    @CsvSource({ "100, 150, 50.0", "100, 50, -50.0", "100, 0, -100.0", "100, 100, 0.0", "100, -50, -150.0",
            "0, 100, ", "-10, 100, " })
    void change(BigDecimal previous, BigDecimal current, BigDecimal expected) {
        assertThat(Percentage.change(previous, current)).isEqualTo(expected);
    }
}
