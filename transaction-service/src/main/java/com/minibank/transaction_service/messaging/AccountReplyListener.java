package com.minibank.transaction_service.messaging;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

@Component
public class AccountReplyListener {

    private final JsonMapper jsonMapper;
    private final SagaOrchestrator orchestrator;


    public AccountReplyListener(JsonMapper jsonMapper, SagaOrchestrator orchestrator) {
		this.jsonMapper = jsonMapper;
		this.orchestrator = orchestrator;
	}


	@KafkaListener(topics = Topics.ACCOUNT_REPLIES)
    public void onMessage(String payload) {
        AccountReply reply = jsonMapper.readValue(payload, AccountReply.class);
        orchestrator.onReply(reply);
    }
}