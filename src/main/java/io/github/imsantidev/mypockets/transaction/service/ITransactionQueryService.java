package io.github.imsantidev.mypockets.transaction.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import io.github.imsantidev.mypockets.transaction.entity.TransactionEntity;
import io.github.imsantidev.mypockets.transaction.model.AccountBalance;
import io.github.imsantidev.mypockets.transaction.model.TransactionFilter;

public interface ITransactionQueryService {

    TransactionEntity findByOid(UUID userOid, UUID transactionOid);
    Page<TransactionEntity> search(UUID userOid, TransactionFilter filter, Pageable pageable);
    List<AccountBalance> getBalances(UUID userOid, LocalDate date, ZoneId userZone);
}
