package com.minibank.account_service.messaging;

import java.time.Instant;
import java.util.UUID;

public record AccountReply(
        UUID eventId,
        UUID transferId,
        CommandType commandType,
        boolean success,
        String failureReason,
        Instant occurredAt
) {
}