package com.minibank.transaction_service.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.minibank.transaction_service.domain.Transfer;
import com.minibank.transaction_service.domain.TransferStatus;

public record TransferResponse(
        UUID id,
        String reference,
        UUID fromAccountId,
        UUID toAccountId,
        BigDecimal amount,
        String currency,
        TransferStatus status,
        String failureReason,
        Instant createdAt
) {

    public static TransferResponse from(Transfer t) {
        return new TransferResponse(
                t.getId(),
                t.getReference(),
                t.getFromAccountId(),
                t.getToAccountId(),
                t.getAmount(),
                t.getCurrency(),
                t.getStatus(),
                t.getFailureReason(),
                t.getCreatedAt());
    }
}