package io.github.imsantidev.mypockets.account.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import io.github.imsantidev.mypockets.account.repository.AccountRepository;
import io.github.imsantidev.mypockets.account.service.IAccountQueryService;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AccountQueryService implements IAccountQueryService {

    private final AccountRepository accountRepository;

    /**
     * Finds an account of the user. An account of another user is reported as not found, so the
     * result never reveals that it exists.
     */
    @Transactional(readOnly = true)
    @Override
    public AccountEntity findByOid(UUID userOid, UUID accountOid) {
        return accountRepository.findByOidAndUserOid(accountOid, userOid)
                .orElseThrow(() -> new MPException("error.account.notFound", HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    @Override
    public List<AccountEntity> getAll(UUID userOid, boolean active) {
        return accountRepository.findAllByUserOidAndActiveOrderByNameAsc(userOid, active);
    }
}
