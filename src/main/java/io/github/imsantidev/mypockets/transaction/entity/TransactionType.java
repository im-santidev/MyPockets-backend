package io.github.imsantidev.mypockets.transaction.entity;

import lombok.RequiredArgsConstructor;

/**
 * Direction of the money. An income only has a destination account, an expense only has a source
 * account, and a transfer has both.
 */
@RequiredArgsConstructor
public enum TransactionType {
    INCOME(false, true),
    EXPENSE(true, false),
    TRANSFER(true, true);

    private final boolean hasSourceAccount;
    private final boolean hasDestinationAccount;

    public boolean hasSourceAccount() {
        return hasSourceAccount;
    }

    public boolean hasDestinationAccount() {
        return hasDestinationAccount;
    }

    /**
     * Transfers have no subcategory because moving money is neither earning nor spending it.
     */
    public boolean hasSubcategory() {
        return this != TRANSFER;
    }
}
