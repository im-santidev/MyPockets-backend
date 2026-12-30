package io.github.imsantidev.mypockets.transaction.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import io.github.imsantidev.mypockets.category.entity.SubcategoryEntity;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Money that enters, leaves or moves between the accounts of a user. Amounts are always positive: the
 * type gives the direction. Transactions are voided with {@code active} instead of deleted, and voided
 * ones do not count in the balance.
 */
@Getter
@Setter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@Entity
@Table(name = "transactions",
        indexes = {
                @Index(name = "idx_transactions_user_oid_date", columnList = "user_oid, date"),
                @Index(name = "idx_transactions_source_account_oid", columnList = "source_account_oid"),
                @Index(name = "idx_transactions_destination_account_oid", columnList = "destination_account_oid")
        },
        check = {
                @CheckConstraint(name = "ck_transactions_amounts",
                        constraint = "amount > 0 and (destination_amount is null or destination_amount > 0)"),
                @CheckConstraint(name = "ck_transactions_type_data", constraint = TransactionEntity.TYPE_DATA_CHECK)
        })
public class TransactionEntity {

    /**
     * Data that each type must and must not have:
     * <ul>
     * <li>{@code INCOME} and {@code REFUND}: destination account and subcategory; no source account or
     * destination amount.</li>
     * <li>{@code EXPENSE}: source account and subcategory; no destination account or destination amount.</li>
     * <li>{@code TRANSFER}: source and destination accounts, which must be different; no subcategory. The
     * destination amount is optional.</li>
     * </ul>
     * It repeats the validation of the service as a last barrier. Only the service checks that the
     * destination amount is present when the currencies differ, because they are in another table.
     */
    static final String TYPE_DATA_CHECK = """
            (type in ('INCOME', 'REFUND') and source_account_oid is null and destination_account_oid is not null \
            and subcategory_oid is not null and destination_amount is null) \
            or (type = 'EXPENSE' and source_account_oid is not null and destination_account_oid is null \
            and subcategory_oid is not null and destination_amount is null) \
            or (type = 'TRANSFER' and source_account_oid is not null and destination_account_oid is not null \
            and source_account_oid <> destination_account_oid and subcategory_oid is null)""";

    private static final int MONEY_SCALE = 2;

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Setter(lombok.AccessLevel.NONE)
    private UUID oid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_oid", nullable = false, updatable = false)
    @Setter(lombok.AccessLevel.NONE)
    private UserEntity user;

    @Column(length = 50, nullable = false)
    @Enumerated(EnumType.STRING)
    private TransactionType type;

    /**
     * Account the money leaves. Missing in an income or a refund.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_account_oid")
    private AccountEntity sourceAccount;

    /**
     * Account the money enters. Missing in an expense.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_account_oid")
    private AccountEntity destinationAccount;

    /**
     * Missing in a transfer.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subcategory_oid")
    private SubcategoryEntity subcategory;

    @Column(precision = 19, scale = MONEY_SCALE, nullable = false)
    private BigDecimal amount;

    /**
     * Money that enters the destination account, in its currency. Only present in a transfer between
     * different currencies; in any other case the destination receives {@code amount}.
     */
    @Column(name = "destination_amount", precision = 19, scale = MONEY_SCALE)
    private BigDecimal destinationAmount;

    /**
     * Day of the transaction for the user, without time or time zone.
     */
    @Column(nullable = false)
    private LocalDate date;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private boolean active;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @Setter(lombok.AccessLevel.NONE)
    private Instant createdAt;

    public TransactionEntity(UserEntity user) {
        this.user = user;
        this.active = true;
    }

    /**
     * Stores the amount with two decimals. A value with more decimals is rejected, never rounded.
     */
    public void setAmount(BigDecimal amount) {
        this.amount = amount.setScale(MONEY_SCALE);
    }

    public void setDestinationAmount(BigDecimal destinationAmount) {
        this.destinationAmount = destinationAmount == null ? null : destinationAmount.setScale(MONEY_SCALE);
    }

    /**
     * Stores the description without outer spaces. A blank one is stored as {@code null}.
     */
    public void setDescription(String description) {
        this.description = description == null || description.isBlank() ? null : description.trim();
    }
}
