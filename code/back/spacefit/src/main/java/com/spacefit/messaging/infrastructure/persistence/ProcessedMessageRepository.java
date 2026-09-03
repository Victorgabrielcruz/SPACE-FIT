package com.spacefit.messaging.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedMessageRepository extends JpaRepository<ProcessedMessageEntity, ProcessedMessageId> {
}
