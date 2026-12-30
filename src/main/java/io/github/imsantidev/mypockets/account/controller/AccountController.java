package io.github.imsantidev.mypockets.account.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.account.dto.AccountDto;
import io.github.imsantidev.mypockets.account.dto.CreateAccountRequest;
import io.github.imsantidev.mypockets.account.dto.UpdateAccountRequest;
import io.github.imsantidev.mypockets.account.dto.UpdateAccountStatusRequest;
import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import io.github.imsantidev.mypockets.account.service.IAccountCommandService;
import io.github.imsantidev.mypockets.account.service.IAccountQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Manages the accounts of the current user, who is always taken from the token.
 */
@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final IAccountQueryService accountQueryService;
    private final IAccountCommandService accountCommandService;

    @PostMapping
    public ResponseEntity<AccountDto> create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateAccountRequest request) {
        AccountEntity account = accountCommandService.create(currentUserOid(jwt), request.name(),
                request.type(), request.currency(), request.initialBalance());
        return ResponseEntity.status(HttpStatus.CREATED).body(AccountDto.fromEntity(account));
    }

    /**
     * Returns the active accounts, or the archived ones if {@code active} is {@code false}.
     */
    @GetMapping
    public ResponseEntity<List<AccountDto>> getAll(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "true") boolean active) {
        List<AccountDto> accounts = accountQueryService.getAll(currentUserOid(jwt), active).stream()
                .map(AccountDto::fromEntity)
                .toList();
        return ResponseEntity.ok(accounts);
    }

    @GetMapping("/{accountOid}")
    public ResponseEntity<AccountDto> getByOid(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID accountOid) {
        AccountEntity account = accountQueryService.findByOid(currentUserOid(jwt), accountOid);
        return ResponseEntity.ok(AccountDto.fromEntity(account));
    }

    @PutMapping("/{accountOid}")
    public ResponseEntity<AccountDto> update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID accountOid,
            @Valid @RequestBody UpdateAccountRequest request) {
        AccountEntity account = accountCommandService.update(currentUserOid(jwt), accountOid, request.name(),
                request.initialBalance());
        return ResponseEntity.ok(AccountDto.fromEntity(account));
    }

    @PatchMapping("/{accountOid}/status")
    public ResponseEntity<AccountDto> changeStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID accountOid,
            @Valid @RequestBody UpdateAccountStatusRequest request) {
        AccountEntity account = accountCommandService.changeStatus(currentUserOid(jwt), accountOid, request.active());
        return ResponseEntity.ok(AccountDto.fromEntity(account));
    }

    private static UUID currentUserOid(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
