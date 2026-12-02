package com.minibank.account_service.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

@Component
public class AccountCommandListener {

    private static final Logger log = LoggerFactory.getLogger(AccountCommandListener.class);

    private final JsonMapper jsonMapper;
    private final AccountCommandHandler handler;

    public AccountCommandListener(JsonMapper jsonMapper, AccountCommandHandler handler) {
        this.jsonMapper = jsonMapper;
        this.handler = handler;
    }

    @KafkaListener(topics = Topics.ACCOUNT_COMMANDS)
    public void onMessage(String payload) {
        log.info("Received command: {}", payload);
        AccountCommand command = jsonMapper.readValue(payload, AccountCommand.class);
        handler.handle(command);
    }
}