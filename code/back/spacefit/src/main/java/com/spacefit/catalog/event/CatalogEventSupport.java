package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Classe utilitária de suporte, interna ao pacote, usada pelos eventos versionados do
 * {@code catalog} para validar invariantes comuns (campos obrigatórios, tipo esperado, versão
 * do esquema e consistência entre o agregado do evento e o agregado do payload) no momento
 * da criação de cada record de evento.
 */
final class CatalogEventSupport {

	/** Construtor privado: classe utilitária, não deve ser instanciada. */
	private CatalogEventSupport() {}

	/**
	 * Valida os campos obrigatórios e as invariantes de um evento de catálogo antes de sua criação.
	 *
	 * @param eventId identificador único do evento, não pode ser {@code null}
	 * @param eventType tipo declarado do evento, deve ser igual a {@code expectedType}
	 * @param occurredAt instante de ocorrência do evento, não pode ser {@code null}
	 * @param correlationId identificador de correlação, não pode ser {@code null}
	 * @param aggregateId identificador do agregado de origem, não pode ser {@code null}
	 * @param version versão do esquema do evento, deve ser {@code 1}
	 * @param payload payload do evento, não pode ser {@code null}
	 * @param expectedType tipo de evento esperado para este contrato
	 * @param payloadAggregateId identificador de agregado presente no payload, deve ser igual a {@code aggregateId}
	 * @throws NullPointerException se algum campo obrigatório for {@code null}
	 * @throws IllegalArgumentException se o tipo, a versão ou o agregado forem inconsistentes
	 */
	static void validate(UUID eventId, String eventType, Instant occurredAt, UUID correlationId,
			UUID aggregateId, int version, Object payload, String expectedType,
			UUID payloadAggregateId) {
		Objects.requireNonNull(eventId, "Event id is required");
		Objects.requireNonNull(occurredAt, "Event timestamp is required");
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(aggregateId, "Aggregate id is required");
		Objects.requireNonNull(payload, "Event payload is required");
		if (!expectedType.equals(eventType)) {
			throw new IllegalArgumentException("Event type must be " + expectedType);
		}
		if (version != 1) {
			throw new IllegalArgumentException(expectedType + " schema version must be 1");
		}
		if (!aggregateId.equals(payloadAggregateId)) {
			throw new IllegalArgumentException("Aggregate id must match the payload aggregate id");
		}
	}

	/**
	 * Garante que um identificador {@link UUID} obrigatório não seja {@code null}.
	 *
	 * @param value identificador a validar
	 * @param message mensagem usada na exceção caso o valor seja {@code null}
	 * @return o próprio {@code value}, quando não nulo
	 * @throws NullPointerException se {@code value} for {@code null}
	 */
	static UUID required(UUID value, String message) {
		return Objects.requireNonNull(value, message);
	}

	/**
	 * Garante que um instante obrigatório não seja {@code null}.
	 *
	 * @param value instante a validar
	 * @param message mensagem usada na exceção caso o valor seja {@code null}
	 * @return o próprio {@code value}, quando não nulo
	 * @throws NullPointerException se {@code value} for {@code null}
	 */
	static Instant required(Instant value, String message) {
		return Objects.requireNonNull(value, message);
	}
}
