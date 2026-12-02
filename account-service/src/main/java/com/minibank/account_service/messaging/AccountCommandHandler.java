package com.minibank.account_service.messaging;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minibank.account_service.domain.Account;
import com.minibank.account_service.exception.AccountNotFoundException;
import com.minibank.account_service.exception.BusinessRuleException;
import com.minibank.account_service.repository.AccountRepository;

@Service
public class AccountCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(AccountCommandHandler.class);

    private final AccountRepository accountRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final OutboxWriter outboxWriter;

    public AccountCommandHandler(AccountRepository accountRepository,
                                 ProcessedEventRepository processedEventRepository,
                                 OutboxWriter outboxWriter) {
        this.accountRepository = accountRepository;
        this.processedEventRepository = processedEventRepository;
        this.outboxWriter = outboxWriter;
    }

    @Transactional
    public void handle(AccountCommand command) {

        // 1. Inbox: duplicate? → skip
        if (processedEventRepository.existsById(command.eventId())) {
            log.info("Duplicate command {} ignored", command.eventId());
            return;
        }

        // 2 + 3. Lock the account and apply the command
        boolean success;
        String failureReason = null;
        try {
            Account account = accountRepository.findByIdForUpdate(command.accountId())
                    .orElseThrow(() -> new AccountNotFoundException(command.accountId()));

            switch (command.type()) {
                case DEBIT  -> account.debit(command.amount());
                case CREDIT -> account.credit(command.amount());
                case REFUND -> account.refund(command.amount());
            }
            success = true;

        } catch (BusinessRuleException ex) {
            success = false;
            failureReason = ex.getCode();            // e.g. INSUFFICIENT_FUNDS
        } catch (AccountNotFoundException ex) {
            success = false;
            failureReason = "ACCOUNT_NOT_FOUND";
        }

        // 4. Inbox: remember this eventId (PK → a parallel duplicate fails here)
        processedEventRepository.save(ProcessedEvent.of(command.eventId()));

        // 5. Reply through the outbox (same transaction)
        AccountReply reply = new AccountReply(
                UUID.randomUUID(),
                command.transferId(),
                command.type(),
                success,
                failureReason,
                Instant.now());
        outboxWriter.enqueue(Topics.ACCOUNT_REPLIES, command.transferId().toString(), reply);

        log.info("{} for transfer {} → success={} reason={}",
                command.type(), command.transferId(), success, failureReason);
    }
}