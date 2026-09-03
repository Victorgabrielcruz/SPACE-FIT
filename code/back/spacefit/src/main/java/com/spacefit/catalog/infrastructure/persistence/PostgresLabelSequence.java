package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.port.LabelSequence;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class PostgresLabelSequence implements LabelSequence {
	private final EntityManager entityManager;
	PostgresLabelSequence(EntityManager entityManager) { this.entityManager = entityManager; }
	@Override @Transactional
	public long nextValue() {
		Number value = (Number) entityManager.createNativeQuery("select nextval('catalog.label_code_seq')").getSingleResult();
		return value.longValue();
	}
}
