package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.port.LabelSequence;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação do port {@link LabelSequence} que gera códigos de etiqueta usando a sequence
 * nativa {@code catalog.label_code_seq} do PostgreSQL, garantindo geração atômica e sem
 * colisões concorrentes — evitando a abordagem de calcular o próximo código via
 * {@code MAX(code) + 1}, que seria vulnerável a condições de corrida.
 */
@Component
class PostgresLabelSequence implements LabelSequence {
	private final EntityManager entityManager;
	/** @param entityManager contexto JPA usado para consultar a sequence do PostgreSQL */
	PostgresLabelSequence(EntityManager entityManager) { this.entityManager = entityManager; }
	/**
	 * Implementa {@link LabelSequence#nextValue()}, obtendo o próximo valor da sequence nativa
	 * {@code catalog.label_code_seq} através de {@code nextval(...)}.
	 *
	 * @return o próximo valor único da sequence, usado para compor o código da etiqueta
	 */
	@Override @Transactional
	public long nextValue() {
		Number value = (Number) entityManager.createNativeQuery("select nextval('catalog.label_code_seq')").getSingleResult();
		return value.longValue();
	}
}
