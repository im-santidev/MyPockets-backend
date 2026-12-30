package io.github.imsantidev.mypockets.account.entity;

import lombok.RequiredArgsConstructor;

/**
 * Kind of account. Only the types that can represent debt accept a negative balance.
 */
@RequiredArgsConstructor
public enum AccountType {
    CASH(false),
    BANK(true),
    CREDIT_CARD(true),
    DIGITAL_WALLET(false);

    private final boolean allowsNegativeBalance;

    public boolean allowsNegativeBalance() {
        return allowsNegativeBalance;
    }
}
