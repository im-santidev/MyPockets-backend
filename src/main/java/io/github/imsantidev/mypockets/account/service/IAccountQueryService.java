package io.github.imsantidev.mypockets.account.service;

import java.util.List;
import java.util.UUID;

import io.github.imsantidev.mypockets.account.entity.AccountEntity;

public interface IAccountQueryService {

    AccountEntity findByOid(UUID userOid, UUID accountOid);
    List<AccountEntity> getAll(UUID userOid, boolean active);
}
