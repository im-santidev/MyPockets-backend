package io.github.imsantidev.mypockets.transaction.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Money that entered an account minus the money that left it.
 */
public record AccountMovementTotal(UUID accountOid, BigDecimal total) {
}
