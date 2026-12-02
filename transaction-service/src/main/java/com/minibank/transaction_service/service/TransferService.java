package com.minibank.transaction_service.service;


import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minibank.transaction_service.domain.Transfer;
import com.minibank.transaction_service.dto.TransferRequest;
import com.minibank.transaction_service.dto.TransferResponse;
import com.minibank.transaction_service.exception.BusinessRuleException;
import com.minibank.transaction_service.messaging.AccountCommand;
import com.minibank.transaction_service.messaging.CommandType;
import com.minibank.transaction_service.messaging.OutboxWriter;
import com.minibank.transaction_service.messaging.Topics;
import com.minibank.transaction_service.repository.TransferRepository;

@Service
public class TransferService {

    private final TransferRepository transferRepository;
    private final TransactionIdGenerator transactionIdGenerator;
    private final OutboxWriter outboxWriter;                       // 🆕

    public TransferService(TransferRepository transferRepository,
                           TransactionIdGenerator transactionIdGenerator,
                           OutboxWriter outboxWriter) {
        this.transferRepository = transferRepository;
        this.transactionIdGenerator = transactionIdGenerator;
        this.outboxWriter = outboxWriter;
    }

    @Transactional
    public TransferResponse start(String idempotencyKey, TransferRequest request) {

        // 1. Idempotency check (same as Day 2)
        Optional<Transfer> existing = transferRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            Transfer previous = existing.get();
            if (!isSameRequest(previous, request)) {
                throw new BusinessRuleException("IDEMPOTENCY_KEY_REUSED",
                        "Idempotency-Key was already used for a different transfer");
            }
            return TransferResponse.from(previous);
        }

        // 2. Same-account check (same as Day 2)
        if (request.fromAccountId().equals(request.toAccountId())) {
            throw new BusinessRuleException("SAME_ACCOUNT", "Cannot transfer to the same account");
        }

        // 3. 🆕 Save the transfer as PENDING (no money moves here!)
        Transfer transfer = Transfer.pending(
                transactionIdGenerator.next(),
                idempotencyKey,
                request.fromAccountId(),
                request.toAccountId(),
                request.amount());
        Transfer saved = transferRepository.saveAndFlush(transfer);

        // 4. 🆕 First saga step: ask account-service to DEBIT the sender
        AccountCommand debit = new AccountCommand(
                UUID.randomUUID(),              // eventId: unique per message
                saved.getId(),                  // transferId: which saga
                CommandType.DEBIT,
                request.fromAccountId(),        // which account
                request.amount(),
                Instant.now());
        outboxWriter.enqueue(Topics.ACCOUNT_COMMANDS,
                request.fromAccountId().toString(),   // Kafka key = accountId → ordering
                debit);

        // 5. Return PENDING. The rest happens in the background.
        return TransferResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public TransferResponse get(UUID id) {
        return transferRepository.findById(id)
                .map(TransferResponse::from)
                .orElseThrow(() -> new BusinessRuleException("TRANSFER_NOT_FOUND",
                        "Transfer not found: " + id));
    }

    private boolean isSameRequest(Transfer previous, TransferRequest request) {
        return previous.getFromAccountId().equals(request.fromAccountId())
                && previous.getToAccountId().equals(request.toAccountId())
                && previous.getAmount().compareTo(request.amount()) == 0;
    }
}