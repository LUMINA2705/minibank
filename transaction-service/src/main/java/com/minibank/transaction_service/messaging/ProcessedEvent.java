package com.minibank.transaction_service.messaging;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "processed_events")
public class ProcessedEvent {
	
	@Id
	@Column(name = "event_id", updatable = false)
	private UUID eventId;
	
	@Column(name = "processed_at", nullable = false)
	private Instant processedAt;

	protected ProcessedEvent() {
	}

	public UUID getEventId() {
		return eventId;
	}

	public Instant getProcessedAt() {
		return processedAt;
	}


	public static ProcessedEvent of(UUID eventId) {
		ProcessedEvent processedEvent=new ProcessedEvent();
		processedEvent.eventId =eventId;
		processedEvent.processedAt = Instant.now();
		
		return processedEvent;
	}
}
