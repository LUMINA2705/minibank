package com.minibank.transaction_service.messaging;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minibank.transaction_service.domain.Transfer;
import com.minibank.transaction_service.repository.TransferRepository;

@Service
public class SagaOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(SagaOrchestrator.class);

    private final TransferRepository transferRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final OutboxWriter outboxWriter;

    public SagaOrchestrator(TransferRepository transferRepository,
                            ProcessedEventRepository processedEventRepository,
                            OutboxWriter outboxWriter) {
        this.transferRepository = transferRepository;
        this.processedEventRepository = processedEventRepository;
        this.outboxWriter = outboxWriter;
    }

    @Transactional
    public void onReply(AccountReply reply) {

        // 1. Inbox: duplicate reply? → skip
        if (processedEventRepository.existsById(reply.eventId())) {
            log.info("Duplicate reply {} ignored", reply.eventId());
            return;
        }

        // 2. Find the saga this reply belongs to
        Transfer transfer = transferRepository.findById(reply.transferId())
                .orElseThrow(() -> new IllegalStateException("Unknown transfer " + reply.transferId()));

        // 3. Decide the next step
        switch (reply.commandType()) {
            case DEBIT -> {
                if (reply.success()) {
                    transfer.markDebited();
                    sendCommand(transfer, CommandType.CREDIT, transfer.getToAccountId());
                } else {
                    transfer.markFailed(reply.failureReason());      // nothing to undo
                }
            }
            case CREDIT -> {
                if (reply.success()) {
                    transfer.markCompleted();                        // 🎉
                } else {
                    transfer.markRefunding(reply.failureReason());   // compensate
                    sendCommand(transfer, CommandType.REFUND, transfer.getFromAccountId());
                }
            }
            case REFUND -> {
                if (reply.success()) {
                    transfer.markFailed("REFUNDED");                 // keeps the original reason
                } else {
                    // A refund should never fail. Leave it REFUNDING and alert a human.
                    log.error("REFUND FAILED for transfer {}: {}; manual action needed",
                            transfer.getReference(), reply.failureReason());
                }
            }
        }

        // 4. Remember this reply
        processedEventRepository.save(ProcessedEvent.of(reply.eventId()));

        log.info("Transfer {} is now {}", transfer.getReference(), transfer.getStatus());
    }

    private void sendCommand(Transfer transfer, CommandType type, UUID accountId) {
        AccountCommand command = new AccountCommand(
                UUID.randomUUID(), transfer.getId(), type, accountId,
                transfer.getAmount(), Instant.now());
        outboxWriter.enqueue(Topics.ACCOUNT_COMMANDS, accountId.toString(), command);
    }
}