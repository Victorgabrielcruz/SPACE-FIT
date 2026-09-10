package com.spacefit.identity.domain.audit;

import com.spacefit.identity.domain.DomainValidationException;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Entidade de domínio (imutável) que representa um registro de auditoria de uma ação sensível
 * realizada no sistema SPACE-FIT.
 *
 * <p>Um {@code AuditLog} é sempre criado através do factory method estático {@link #record}, que
 * delega para o construtor privado responsável por validar e normalizar todos os campos. As
 * principais invariantes garantidas por esta classe são:</p>
 * <ul>
 *   <li>{@code resourceType} e {@code resourceId} são obrigatórios, não podem estar em branco e
 *       têm limites máximos de tamanho ({@value #MAX_RESOURCE_TYPE_LENGTH} e
 *       {@value #MAX_RESOURCE_ID_LENGTH} caracteres, respectivamente);</li>
 *   <li>o mapa de {@code metadata} é limitado a {@value #MAX_METADATA_ENTRIES} entradas e
 *       {@value #MAX_METADATA_TOTAL_LENGTH} caracteres no total, com cada valor limitado a
 *       {@value #MAX_METADATA_VALUE_LENGTH} caracteres;</li>
 *   <li>somente chaves de metadados presentes em {@link AuditAction#allowedMetadataKeys()} são
 *       aceitas para a ação informada;</li>
 *   <li>chaves de metadados que contenham fragmentos sensíveis (senha, token, cookie, sessão
 *       etc.) são proibidas, prevenindo vazamento acidental de dados confidenciais no log de
 *       auditoria.</li>
 * </ul>
 */
public final class AuditLog {

	private static final int MAX_RESOURCE_TYPE_LENGTH = 80;
	private static final int MAX_RESOURCE_ID_LENGTH = 160;
	private static final int MAX_METADATA_ENTRIES = 20;
	private static final int MAX_METADATA_VALUE_LENGTH = 512;
	private static final int MAX_METADATA_TOTAL_LENGTH = 4_096;
	// Fragmentos de chave (em minúsculas) que, se contidos no nome da chave de metadado,
	// indicam risco de exposição de dado sensível e por isso são bloqueados.
	private static final Set<String> FORBIDDEN_KEY_FRAGMENTS = Set.of(
			"password", "senha", "secret", "token", "cookie", "session", "pickupcode",
			"pickup_code", "authorization", "credential", "ciphertext", "encryptionkey", "encryption_key");

	private final UUID id;
	private final UUID userId;
	private final AuditAction action;
	private final String resourceType;
	private final String resourceId;
	private final Instant timestamp;
	private final UUID correlationId;
	private final Map<String, String> metadata;

	/**
	 * Constrói e valida um registro de auditoria completo.
	 *
	 * @param id identificador único do registro de auditoria; obrigatório
	 * @param userId identificador do usuário que executou a ação; pode ser {@code null} quando a
	 *        ação for executada pelo próprio sistema
	 * @param action tipo de ação auditada; obrigatório
	 * @param resourceType tipo do recurso afetado (por exemplo, "Product"); obrigatório
	 * @param resourceId identificador do recurso afetado; obrigatório
	 * @param timestamp momento em que a ação ocorreu; obrigatório
	 * @param correlationId identificador de correlação para rastrear ações relacionadas; obrigatório
	 * @param metadata mapa de metadados adicionais da ação, restrito às chaves permitidas por
	 *        {@code action}; pode ser {@code null} ou vazio
	 * @throws DomainValidationException se {@code resourceType} ou {@code resourceId} forem
	 *         inválidos ou excederem o tamanho máximo permitido
	 * @throws InvalidAuditMetadataException se os metadados violarem qualquer uma das regras de
	 *         quantidade, tamanho, chave permitida ou chave sensível proibida
	 */
	private AuditLog(UUID id, UUID userId, AuditAction action, String resourceType, String resourceId,
			Instant timestamp, UUID correlationId, Map<String, String> metadata) {
		this.id = Objects.requireNonNull(id, "Audit id is required");
		this.userId = userId;
		this.action = Objects.requireNonNull(action, "Audit action is required");
		this.resourceType = normalizeRequired(resourceType, MAX_RESOURCE_TYPE_LENGTH, "Resource type");
		this.resourceId = normalizeRequired(resourceId, MAX_RESOURCE_ID_LENGTH, "Resource id");
		this.timestamp = Objects.requireNonNull(timestamp, "Audit timestamp is required");
		this.correlationId = Objects.requireNonNull(correlationId, "Correlation id is required");
		this.metadata = validateMetadata(action, metadata);
	}

	/**
	 * Factory method público para criação de um {@link AuditLog} válido.
	 *
	 * <p>Este é o único ponto de entrada recomendado para criar instâncias desta classe,
	 * garantindo que todas as regras de validação sejam aplicadas.</p>
	 *
	 * @param id identificador único do registro de auditoria
	 * @param userId identificador do usuário que executou a ação, ou {@code null} se for o sistema
	 * @param action tipo de ação auditada
	 * @param resourceType tipo do recurso afetado
	 * @param resourceId identificador do recurso afetado
	 * @param timestamp momento em que a ação ocorreu
	 * @param correlationId identificador de correlação da ação
	 * @param metadata metadados adicionais da ação
	 * @return uma nova instância imutável e validada de {@link AuditLog}
	 * @throws DomainValidationException se os campos obrigatórios forem inválidos
	 * @throws InvalidAuditMetadataException se os metadados forem inválidos
	 */
	public static AuditLog record(UUID id, UUID userId, AuditAction action, String resourceType,
			String resourceId, Instant timestamp, UUID correlationId, Map<String, String> metadata) {
		return new AuditLog(id, userId, action, resourceType, resourceId, timestamp, correlationId, metadata);
	}

	/**
	 * Normaliza (remove espaços nas extremidades) e valida um campo textual obrigatório.
	 *
	 * @param value valor bruto informado
	 * @param maximumLength tamanho máximo permitido, após normalização
	 * @param fieldName nome do campo, usado nas mensagens de erro
	 * @return o valor normalizado (sem espaços nas extremidades)
	 * @throws DomainValidationException se o valor for nulo, em branco ou exceder o tamanho máximo
	 */
	private static String normalizeRequired(String value, int maximumLength, String fieldName) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException(fieldName + " is required");
		}
		String normalized = value.trim();
		if (normalized.length() > maximumLength) {
			throw new DomainValidationException(fieldName + " exceeds " + maximumLength + " characters");
		}
		return normalized;
	}

	/**
	 * Valida o mapa de metadados de acordo com as regras de quantidade, tamanho e allowlist de
	 * chaves definidas por {@code action}.
	 *
	 * @param action ação de auditoria que determina quais chaves de metadados são aceitas
	 * @param metadata mapa bruto de metadados informado; pode ser {@code null}
	 * @return um mapa imutável com os metadados validados e normalizados, preservando a ordem de
	 *         inserção; mapa vazio caso {@code metadata} seja {@code null} ou vazio
	 * @throws InvalidAuditMetadataException se o número de entradas, o tamanho total, uma chave
	 *         não permitida para a ação, ou uma chave sensível violar as regras de auditoria
	 */
	private static Map<String, String> validateMetadata(AuditAction action, Map<String, String> metadata) {
		if (metadata == null || metadata.isEmpty()) {
			return Map.of();
		}
		if (metadata.size() > MAX_METADATA_ENTRIES) {
			throw new InvalidAuditMetadataException("Audit metadata exceeds 20 entries");
		}
		LinkedHashMap<String, String> validated = new LinkedHashMap<>();
		int totalLength = 0;
		for (Map.Entry<String, String> entry : metadata.entrySet()) {
			String key = normalizeMetadataKey(entry.getKey());
			String value = normalizeMetadataValue(entry.getValue());
			if (!action.allowedMetadataKeys().contains(key)) {
				throw new InvalidAuditMetadataException("Metadata key is not allowed for " + action + ": " + key);
			}
			totalLength += key.length() + value.length();
			if (totalLength > MAX_METADATA_TOTAL_LENGTH) {
				throw new InvalidAuditMetadataException("Audit metadata exceeds 4096 characters");
			}
			validated.put(key, value);
		}
		return Collections.unmodifiableMap(validated);
	}

	/**
	 * Normaliza e valida uma chave de metadado, rejeitando chaves nulas, em branco ou que
	 * contenham fragmentos associados a dados sensíveis (senha, token, sessão etc.).
	 *
	 * @param key chave bruta do metadado
	 * @return a chave normalizada (sem espaços nas extremidades)
	 * @throws InvalidAuditMetadataException se a chave for nula, em branco ou considerada sensível
	 */
	private static String normalizeMetadataKey(String key) {
		if (key == null || key.isBlank()) {
			throw new InvalidAuditMetadataException("Audit metadata key is required");
		}
		String normalized = key.trim();
		String lowerCaseKey = normalized.toLowerCase(Locale.ROOT);
		if (FORBIDDEN_KEY_FRAGMENTS.stream().anyMatch(lowerCaseKey::contains)) {
			throw new InvalidAuditMetadataException("Sensitive metadata key is forbidden: " + normalized);
		}
		return normalized;
	}

	/**
	 * Normaliza e valida um valor de metadado.
	 *
	 * @param value valor bruto do metadado
	 * @return o valor normalizado (sem espaços nas extremidades)
	 * @throws InvalidAuditMetadataException se o valor for nulo ou exceder o tamanho máximo permitido
	 */
	private static String normalizeMetadataValue(String value) {
		if (value == null) {
			throw new InvalidAuditMetadataException("Audit metadata value cannot be null");
		}
		String normalized = value.trim();
		if (normalized.length() > MAX_METADATA_VALUE_LENGTH) {
			throw new InvalidAuditMetadataException("Audit metadata value exceeds 512 characters");
		}
		return normalized;
	}

	/** @return o identificador único deste registro de auditoria */
	public UUID id() { return id; }
	/** @return o identificador do usuário que executou a ação, ou {@code null} se foi o sistema */
	public UUID userId() { return userId; }
	/** @return a ação de auditoria registrada */
	public AuditAction action() { return action; }
	/** @return o tipo do recurso afetado pela ação */
	public String resourceType() { return resourceType; }
	/** @return o identificador do recurso afetado pela ação */
	public String resourceId() { return resourceId; }
	/** @return o momento (timestamp) em que a ação ocorreu */
	public Instant timestamp() { return timestamp; }
	/** @return o identificador de correlação usado para rastrear ações relacionadas */
	public UUID correlationId() { return correlationId; }
	/** @return o mapa imutável de metadados adicionais associados à ação */
	public Map<String, String> metadata() { return metadata; }
}
