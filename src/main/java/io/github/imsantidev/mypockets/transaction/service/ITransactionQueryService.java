package io.github.imsantidev.mypockets.transaction.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import io.github.imsantidev.mypockets.transaction.entity.TransactionEntity;
import io.github.imsantidev.mypockets.transaction.entity.TransactionType;
import io.github.imsantidev.mypockets.transaction.model.AccountBalance;
import io.github.imsantidev.mypockets.transaction.model.MonthlyTotal;
import io.github.imsantidev.mypockets.transaction.model.SubcategoryTotal;
import io.github.imsantidev.mypockets.transaction.model.TransactionFilter;

public interface ITransactionQueryService {

    TransactionEntity findByOid(UUID userOid, UUID transactionOid);
    Page<TransactionEntity> search(UUID userOid, TransactionFilter filter, Pageable pageable);
    List<AccountBalance> getBalances(UUID userOid, LocalDate date, ZoneId userZone);
    List<MonthlyTotal> getMonthlyTotals(UUID userOid, LocalDate from, LocalDate to);
    List<SubcategoryTotal> getSubcategoryTotals(UUID userOid, LocalDate from, LocalDate to,
            Collection<TransactionType> types);
}
