package com.minibank.account_service.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.minibank.account_service.messaging.OutboxEvent;


public interface OutBoxRepository extends JpaRepository<OutboxEvent, UUID>{

	
	List<OutboxEvent> findTop100BySentAtIsNullOrderByCreatedAtAsc();
}
