package io.github.imsantidev.mypockets.transaction.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.core.config.CurrentUser;
import io.github.imsantidev.mypockets.core.config.UserTimeZone;
import io.github.imsantidev.mypockets.transaction.dto.AccountBalanceDto;
import io.github.imsantidev.mypockets.transaction.service.ITransactionQueryService;
import lombok.RequiredArgsConstructor;

/**
 * Shows the balances of the current user. It belongs to this domain, and not to accounts, because
 * balances are calculated from the transactions.
 */
@RestController
@RequestMapping("/balances")
@RequiredArgsConstructor
public class BalanceController {

    private final ITransactionQueryService transactionQueryService;

    /**
     * Returns the balance of every account at the end of the given day, or of today if it is missing.
     */
    @GetMapping
    public ResponseEntity<List<AccountBalanceDto>> getAll(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestHeader(name = UserTimeZone.HEADER, defaultValue = UserTimeZone.DEFAULT) ZoneId userZone) {
        List<AccountBalanceDto> balances = transactionQueryService
                .getBalances(CurrentUser.oid(jwt), date, userZone).stream()
                .map(AccountBalanceDto::fromBalance)
                .toList();
        return ResponseEntity.ok(balances);
    }
}
