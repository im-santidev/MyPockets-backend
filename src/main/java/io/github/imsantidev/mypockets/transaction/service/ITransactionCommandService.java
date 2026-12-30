package io.github.imsantidev.mypockets.transaction.service;

import java.time.ZoneId;
import java.util.UUID;

import io.github.imsantidev.mypockets.transaction.entity.TransactionEntity;
import io.github.imsantidev.mypockets.transaction.model.TransactionData;

public interface ITransactionCommandService {

    TransactionEntity create(UUID userOid, TransactionData data, ZoneId userZone);
    TransactionEntity update(UUID userOid, UUID transactionOid, TransactionData data, ZoneId userZone);
    TransactionEntity changeStatus(UUID userOid, UUID transactionOid, boolean active);
}
