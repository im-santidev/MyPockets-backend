package io.github.imsantidev.mypockets.report.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Percentages of the reports, with one decimal.
 */
public final class Percentage {

    private static final int SCALE = 1;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Percentage() {
    }

    /**
     * Returns the percentage that a part is of the whole, or {@code null} if the whole is not positive,
     * since the result would have no meaning.
     */
    public static BigDecimal of(BigDecimal part, BigDecimal whole) {
        return whole.signum() <= 0 ? null : part.multiply(HUNDRED).divide(whole, SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Returns how much a value grew or fell, or {@code null} if the previous one is not positive.
     */
    public static BigDecimal change(BigDecimal previous, BigDecimal current) {
        return of(current.subtract(previous), previous);
    }
}
