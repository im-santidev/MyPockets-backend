package io.github.imsantidev.mypockets.account.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import io.github.imsantidev.mypockets.user.entity.UserEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Place where a user keeps or owes money. The type and the currency never change, since that would
 * alter the meaning of its transactions. Accounts are archived instead of deleted.
 */
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@Entity
@Table(name = "accounts", uniqueConstraints = @UniqueConstraint(
        name = "uk_accounts_user_oid_name", columnNames = { "user_oid", "name" }))
public class AccountEntity {

    private static final int MONEY_SCALE = 2;

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID oid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_oid", nullable = false, updatable = false)
    private UserEntity user;

    @Column(length = 100, nullable = false)
    private String name;

    @Column(length = 50, nullable = false, updatable = false)
    @Enumerated(EnumType.STRING)
    private AccountType type;

    @Column(length = 3, nullable = false, updatable = false)
    @Enumerated(EnumType.STRING)
    private AccountCurrency currency;

    /**
     * Money in the account before its first transaction. Debt is negative.
     */
    @Column(name = "initial_balance", precision = 19, scale = MONEY_SCALE, nullable = false)
    private BigDecimal initialBalance;

    @Column(nullable = false)
    @Setter
    private boolean active;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Builder
    private AccountEntity(UserEntity user, String name, AccountType type, AccountCurrency currency,
            BigDecimal initialBalance) {
        this.user = user;
        this.type = type;
        this.currency = currency;
        this.active = true;
        setName(name);
        setInitialBalance(initialBalance);
    }

    public static String normalizeName(String name) {
        return name.trim();
    }

    public void setName(String name) {
        this.name = normalizeName(name);
    }

    /**
     * Stores the balance with two decimals. A value with more decimals is rejected, never rounded.
     */
    public void setInitialBalance(BigDecimal initialBalance) {
        this.initialBalance = initialBalance.setScale(MONEY_SCALE);
    }
}
