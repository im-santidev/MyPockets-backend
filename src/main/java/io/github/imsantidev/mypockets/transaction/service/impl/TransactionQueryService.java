package io.github.imsantidev.mypockets.transaction.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.account.service.IAccountQueryService;
import io.github.imsantidev.mypockets.core.config.StableSort;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.transaction.entity.TransactionEntity;
import io.github.imsantidev.mypockets.transaction.entity.TransactionType;
import io.github.imsantidev.mypockets.transaction.model.AccountBalance;
import io.github.imsantidev.mypockets.transaction.model.AccountMovementTotal;
import io.github.imsantidev.mypockets.transaction.model.MonthlyTotal;
import io.github.imsantidev.mypockets.transaction.model.SubcategoryTotal;
import io.github.imsantidev.mypockets.transaction.model.TransactionFilter;
import io.github.imsantidev.mypockets.transaction.repository.TransactionRepository;
import io.github.imsantidev.mypockets.transaction.repository.TransactionSpecifications;
import io.github.imsantidev.mypockets.transaction.service.ITransactionQueryService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransactionQueryService implements ITransactionQueryService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("date", "amount", "type", "description", "createdAt",
            "sourceAccount.name", "destinationAccount.name", "subcategory.name", "subcategory.category.name");

    private final TransactionRepository transactionRepository;
    private final IAccountQueryService accountQueryService;

    /**
     * Finds a transaction of the user. A transaction of another user is reported as not found, so the
     * result never reveals that it exists.
     */
    @Transactional(readOnly = true)
    @Override
    public TransactionEntity findByOid(UUID userOid, UUID transactionOid) {
        return transactionRepository.findByOidAndUserOid(transactionOid, userOid)
                .orElseThrow(() -> new MPException("error.transaction.notFound", HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    @Override
    public Page<TransactionEntity> search(UUID userOid, TransactionFilter filter, Pageable pageable) {
        return transactionRepository.findAll(TransactionSpecifications.matching(userOid, filter),
                StableSort.of(pageable, SORTABLE_FIELDS));
    }

    /**
     * Calculates the balance of every account at the end of a day: its initial balance plus its
     * movements until then. Active accounts come first, followed by the archived ones.
     *
     * @param date day of the balance, or {@code null} for today
     * @param userZone time zone that decides which day is today
     */
    @Transactional(readOnly = true)
    @Override
    public List<AccountBalance> getBalances(UUID userOid, LocalDate date, ZoneId userZone) {
        LocalDate balanceDate = date != null ? date : LocalDate.now(userZone);
        Map<UUID, BigDecimal> movements = transactionRepository.sumMovementsByAccount(userOid, balanceDate).stream()
                .collect(Collectors.toMap(AccountMovementTotal::accountOid, AccountMovementTotal::total));

        return Stream.of(true, false)
                .flatMap(active -> accountQueryService.getAll(userOid, active).stream())
                .map(account -> new AccountBalance(account, account.getInitialBalance()
                        .add(movements.getOrDefault(account.getOid(), BigDecimal.ZERO))))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public List<MonthlyTotal> getMonthlyTotals(UUID userOid, LocalDate from, LocalDate to) {
        return transactionRepository.sumByMonth(userOid, from, to);
    }

    @Transactional(readOnly = true)
    @Override
    public List<SubcategoryTotal> getSubcategoryTotals(UUID userOid, LocalDate from, LocalDate to,
            Collection<TransactionType> types) {
        return transactionRepository.sumBySubcategory(userOid, from, to, types);
    }
}
