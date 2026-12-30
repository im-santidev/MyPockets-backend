package io.github.imsantidev.mypockets.transaction.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.core.config.CurrentUser;
import io.github.imsantidev.mypockets.core.config.UserTimeZone;
import io.github.imsantidev.mypockets.core.dto.PageResponse;
import io.github.imsantidev.mypockets.transaction.dto.TransactionDto;
import io.github.imsantidev.mypockets.transaction.dto.TransactionRequest;
import io.github.imsantidev.mypockets.transaction.dto.TransactionStatusRequest;
import io.github.imsantidev.mypockets.transaction.entity.TransactionEntity;
import io.github.imsantidev.mypockets.transaction.entity.TransactionType;
import io.github.imsantidev.mypockets.transaction.model.TransactionFilter;
import io.github.imsantidev.mypockets.transaction.service.ITransactionCommandService;
import io.github.imsantidev.mypockets.transaction.service.ITransactionQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Manages the transactions of the current user, who is always taken from the token.
 */
@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final ITransactionQueryService transactionQueryService;
    private final ITransactionCommandService transactionCommandService;

    @PostMapping
    public ResponseEntity<TransactionDto> create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TransactionRequest request,
            @RequestHeader(name = UserTimeZone.HEADER, defaultValue = UserTimeZone.DEFAULT) ZoneId userZone) {
        TransactionEntity transaction = transactionCommandService.create(
                CurrentUser.oid(jwt), request.toData(), userZone);
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionDto.fromEntity(transaction));
    }

    /**
     * Returns the transactions that meet every given filter, the most recent first. Voided ones are
     * only returned if {@code active} is {@code false}.
     */
    @GetMapping
    public ResponseEntity<PageResponse<TransactionDto>> search(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) UUID accountOid,
            @RequestParam(required = false) UUID categoryOid,
            @RequestParam(required = false) UUID subcategoryOid,
            @RequestParam(defaultValue = "true") boolean active,
            @PageableDefault(size = 20, sort = { "date", "createdAt" }, direction = Sort.Direction.DESC)
            Pageable pageable) {
        TransactionFilter filter = new TransactionFilter(
                from, to, type, accountOid, categoryOid, subcategoryOid, active);
        Page<TransactionDto> transactions = transactionQueryService.search(CurrentUser.oid(jwt), filter, pageable)
                .map(TransactionDto::fromEntity);
        return ResponseEntity.ok(PageResponse.from(transactions));
    }

    @GetMapping("/{transactionOid}")
    public ResponseEntity<TransactionDto> getByOid(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID transactionOid) {
        TransactionEntity transaction = transactionQueryService.findByOid(CurrentUser.oid(jwt), transactionOid);
        return ResponseEntity.ok(TransactionDto.fromEntity(transaction));
    }

    @PutMapping("/{transactionOid}")
    public ResponseEntity<TransactionDto> update(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID transactionOid, @Valid @RequestBody TransactionRequest request,
            @RequestHeader(name = UserTimeZone.HEADER, defaultValue = UserTimeZone.DEFAULT) ZoneId userZone) {
        TransactionEntity transaction = transactionCommandService.update(
                CurrentUser.oid(jwt), transactionOid, request.toData(), userZone);
        return ResponseEntity.ok(TransactionDto.fromEntity(transaction));
    }

    @PatchMapping("/{transactionOid}/status")
    public ResponseEntity<TransactionDto> changeStatus(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID transactionOid, @Valid @RequestBody TransactionStatusRequest request) {
        TransactionEntity transaction = transactionCommandService.changeStatus(
                CurrentUser.oid(jwt), transactionOid, request.active());
        return ResponseEntity.ok(TransactionDto.fromEntity(transaction));
    }
}
