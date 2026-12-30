package io.github.imsantidev.mypockets.transaction.entity;

import lombok.RequiredArgsConstructor;

/**
 * Direction of the money. An income only has a destination account, an expense only has a source
 * account, and a transfer has both. A refund is money of a previous expense that comes back: it enters
 * an account like an income, but reports subtract it from the expenses of its subcategory.
 */
@RequiredArgsConstructor
public enum TransactionType {
    INCOME(false, true),
    EXPENSE(true, false),
    TRANSFER(true, true),
    REFUND(false, true);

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
