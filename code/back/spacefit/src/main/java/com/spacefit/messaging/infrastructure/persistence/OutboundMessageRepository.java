package com.spacefit.messaging.infrastructure.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OutboundMessageRepository extends JpaRepository<OutboundMessageEntity, UUID> {

	List<OutboundMessageEntity> findByStatusInAndNextAttemptAtLessThanEqualOrderByOccurredAtAsc(
			Collection<OutboundMessageStatus> statuses, Instant now, Pageable pageable);
}
