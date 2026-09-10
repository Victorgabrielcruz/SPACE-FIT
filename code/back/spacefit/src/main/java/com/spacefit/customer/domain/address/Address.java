package com.spacefit.customer.domain.address;

import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.domain.DomainValidationException;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidade que representa um endereço de entrega brasileiro pertencente a um
 * {@link com.spacefit.customer.domain.customer.Customer}.
 *
 * <p>Um Address sempre pertence a exatamente um Customer (regra 4:
 * "Endereço pertence a um único Customer") e é acessível apenas pelo seu
 * proprietário (regra 5). O campo {@code country} é fixado em {@code BR} no
 * MVP e o {@code state} deve ser uma {@link BrazilianState} válida (regra 6).
 * No máximo um endereço do mesmo Customer pode estar marcado como
 * {@code primary} (regra 7); a promoção/despromoção do endereço principal é
 * orquestrada pelo agregado {@code Customer}, nunca diretamente por quem
 * consome esta classe fora do agregado.</p>
 *
 * <p>O método {@link #snapshot()} produz um
 * {@link com.spacefit.customer.AddressSnapshot} imutável para uso no
 * checkout do módulo Order; alterações posteriores a este Address não
 * afetam snapshots já emitidos (regra 10).</p>
 */
public final class Address {

	private static final int LABEL_MAX_LENGTH = 60;
	private static final int RECIPIENT_MAX_LENGTH = 160;
	private static final int STREET_MAX_LENGTH = 160;
	private static final int NUMBER_MAX_LENGTH = 30;
	private static final int COMPLEMENT_MAX_LENGTH = 120;
	private static final int NEIGHBORHOOD_MAX_LENGTH = 100;
	private static final int CITY_MAX_LENGTH = 100;

	private final UUID id;
	private final UUID customerId;
	private String label;
	private String recipientName;
	private PostalCode postalCode;
	private String street;
	private String number;
	private String complement;
	private String neighborhood;
	private String city;
	private BrazilianState state;
	private final String country;
	private boolean primary;
	private final Instant createdAt;
	private Instant updatedAt;

	private Address(UUID id, UUID customerId, String label, String recipientName, PostalCode postalCode,
			String street, String number, String complement, String neighborhood, String city,
			BrazilianState state, String country, boolean primary, Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "Address id is required");
		this.customerId = Objects.requireNonNull(customerId, "Address customer id is required");
		this.label = optionalText(label, LABEL_MAX_LENGTH, "Address label");
		this.recipientName = requiredText(recipientName, 2, RECIPIENT_MAX_LENGTH, "Recipient name");
		this.postalCode = Objects.requireNonNull(postalCode, "Postal code is required");
		this.street = requiredText(street, 2, STREET_MAX_LENGTH, "Street");
		this.number = requiredText(number, 1, NUMBER_MAX_LENGTH, "Address number");
		this.complement = optionalText(complement, COMPLEMENT_MAX_LENGTH, "Address complement");
		this.neighborhood = requiredText(neighborhood, 2, NEIGHBORHOOD_MAX_LENGTH, "Neighborhood");
		this.city = requiredText(city, 2, CITY_MAX_LENGTH, "City");
		this.state = Objects.requireNonNull(state, "Brazilian state is required");
		this.country = normalizeCountry(country);
		this.primary = primary;
		this.createdAt = Objects.requireNonNull(createdAt, "Address creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Address update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Address update timestamp cannot precede creation");
		}
	}

	/**
	 * Cria um novo endereço não principal para o Customer informado. A
	 * promoção a principal (incluindo a promoção automática do primeiro
	 * endereço, regra 8) é responsabilidade do agregado {@code Customer}.
	 *
	 * @param id identificador gerado para o novo endereço
	 * @param customerId identificador do Customer proprietário
	 * @param label rótulo opcional (por exemplo, "Casa")
	 * @param recipientName nome do destinatário
	 * @param postalCode CEP normalizado
	 * @param street logradouro
	 * @param number número do imóvel (aceita "S/N")
	 * @param complement complemento opcional
	 * @param neighborhood bairro
	 * @param city cidade
	 * @param state UF válida
	 * @param country país, apenas {@code BR} suportado no MVP
	 * @param now instante atual, usado como {@code createdAt}/{@code updatedAt}
	 * @return o novo {@link Address}, não principal
	 * @throws DomainValidationException se algum campo obrigatório for
	 *     inválido ou o país não for {@code BR}
	 */
	public static Address create(UUID id, UUID customerId, String label, String recipientName,
			PostalCode postalCode, String street, String number, String complement, String neighborhood,
			String city, BrazilianState state, String country, Instant now) {
		return new Address(id, customerId, label, recipientName, postalCode, street, number, complement,
				neighborhood, city, state, country, false, now, now);
	}

	/**
	 * Reconstrói um endereço existente a partir dos dados persistidos,
	 * revalidando todas as invariantes de campo.
	 *
	 * @param id identificador do endereço
	 * @param customerId identificador do Customer proprietário
	 * @param label rótulo opcional
	 * @param recipientName nome do destinatário
	 * @param postalCode CEP normalizado
	 * @param street logradouro
	 * @param number número do imóvel
	 * @param complement complemento opcional
	 * @param neighborhood bairro
	 * @param city cidade
	 * @param state UF válida
	 * @param country país persistido
	 * @param primary indica se este é o endereço principal do Customer
	 * @param createdAt instante de criação original
	 * @param updatedAt instante da última atualização
	 * @return o {@link Address} reidratado
	 * @throws DomainValidationException se algum campo obrigatório for
	 *     inválido ou o país não for {@code BR}
	 */
	public static Address restore(UUID id, UUID customerId, String label, String recipientName,
			PostalCode postalCode, String street, String number, String complement, String neighborhood,
			String city, BrazilianState state, String country, boolean primary, Instant createdAt,
			Instant updatedAt) {
		return new Address(id, customerId, label, recipientName, postalCode, street, number, complement,
				neighborhood, city, state, country, primary, createdAt, updatedAt);
	}

	/**
	 * Atualiza os dados cadastrais do endereço, preservando seu status de
	 * principal e seus timestamps de criação.
	 *
	 * @param label novo rótulo opcional
	 * @param recipientName novo nome do destinatário
	 * @param postalCode novo CEP normalizado
	 * @param street novo logradouro
	 * @param number novo número do imóvel
	 * @param complement novo complemento opcional
	 * @param neighborhood novo bairro
	 * @param city nova cidade
	 * @param state nova UF válida
	 * @param country país informado, deve permanecer {@code BR}
	 * @param now instante atual da mutação
	 * @throws DomainValidationException se algum campo obrigatório for
	 *     inválido, o país não for {@code BR}, ou {@code now} retroceder em
	 *     relação a {@code updatedAt}
	 */
	public void update(String label, String recipientName, PostalCode postalCode, String street,
			String number, String complement, String neighborhood, String city, BrazilianState state,
			String country, Instant now) {
		String normalizedLabel = optionalText(label, LABEL_MAX_LENGTH, "Address label");
		String normalizedRecipient = requiredText(recipientName, 2, RECIPIENT_MAX_LENGTH, "Recipient name");
		PostalCode normalizedPostalCode = Objects.requireNonNull(postalCode, "Postal code is required");
		String normalizedStreet = requiredText(street, 2, STREET_MAX_LENGTH, "Street");
		String normalizedNumber = requiredText(number, 1, NUMBER_MAX_LENGTH, "Address number");
		String normalizedComplement = optionalText(complement, COMPLEMENT_MAX_LENGTH, "Address complement");
		String normalizedNeighborhood = requiredText(neighborhood, 2, NEIGHBORHOOD_MAX_LENGTH, "Neighborhood");
		String normalizedCity = requiredText(city, 2, CITY_MAX_LENGTH, "City");
		BrazilianState normalizedState = Objects.requireNonNull(state, "Brazilian state is required");
		normalizeCountry(country);
		requireMutationTime(now);
		this.label = normalizedLabel;
		this.recipientName = normalizedRecipient;
		this.postalCode = normalizedPostalCode;
		this.street = normalizedStreet;
		this.number = normalizedNumber;
		this.complement = normalizedComplement;
		this.neighborhood = normalizedNeighborhood;
		this.city = normalizedCity;
		this.state = normalizedState;
		this.updatedAt = now;
	}

	/**
	 * Marca este endereço como principal do Customer (regra 7). Chamado
	 * apenas pelo agregado {@code Customer}, que garante previamente que
	 * nenhum outro endereço permaneça marcado como principal.
	 *
	 * @param now instante atual da mutação
	 * @throws DomainValidationException se {@code now} retroceder em relação
	 *     a {@code updatedAt}
	 */
	public void markPrimary(Instant now) {
		if (!primary) {
			requireMutationTime(now);
			primary = true;
			updatedAt = now;
		}
	}

	/**
	 * Remove a marcação de principal deste endereço.
	 *
	 * @param now instante atual da mutação
	 * @throws DomainValidationException se {@code now} retroceder em relação
	 *     a {@code updatedAt}
	 */
	public void clearPrimary(Instant now) {
		if (primary) {
			requireMutationTime(now);
			primary = false;
			updatedAt = now;
		}
	}

	/**
	 * Produz um snapshot imutável dos dados de entrega deste endereço, para
	 * uso no checkout do módulo Order. O snapshot não é atualizado quando
	 * este endereço é posteriormente modificado (regra 10).
	 *
	 * @return o {@link AddressSnapshot} correspondente ao estado atual
	 */
	public AddressSnapshot snapshot() {
		return new AddressSnapshot(id, recipientName, postalCode.value(), street, number, complement,
				neighborhood, city, state.name(), country);
	}

	/**
	 * Garante que o instante informado é válido para uma mutação (não nulo e
	 * não anterior ao {@code updatedAt} atual).
	 *
	 * @param now instante atual da mutação
	 * @throws DomainValidationException se {@code now} retroceder em relação
	 *     a {@code updatedAt}
	 */
	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Address update timestamp cannot move backwards");
		}
	}

	/**
	 * Valida e normaliza um campo de texto obrigatório.
	 *
	 * @param value valor bruto informado
	 * @param minLength tamanho mínimo aceito após o trim
	 * @param maxLength tamanho máximo aceito após o trim
	 * @param field nome do campo, usado nas mensagens de erro
	 * @return o valor normalizado (trim)
	 * @throws DomainValidationException se o valor for nulo, vazio ou fora
	 *     do intervalo de tamanho permitido
	 */
	private static String requiredText(String value, int minLength, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException(field + " is required");
		}
		String normalized = value.trim();
		if (normalized.length() < minLength || normalized.length() > maxLength) {
			throw new DomainValidationException(field + " must contain between " + minLength
					+ " and " + maxLength + " characters");
		}
		return normalized;
	}

	/**
	 * Valida e normaliza um campo de texto opcional.
	 *
	 * @param value valor bruto informado, pode ser nulo ou vazio
	 * @param maxLength tamanho máximo aceito após o trim
	 * @param field nome do campo, usado nas mensagens de erro
	 * @return o valor normalizado (trim), ou {@code null} se não informado
	 * @throws DomainValidationException se o valor exceder o tamanho máximo
	 */
	private static String optionalText(String value, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized = value.trim();
		if (normalized.length() > maxLength) {
			throw new DomainValidationException(field + " cannot exceed " + maxLength + " characters");
		}
		return normalized;
	}

	/**
	 * Valida que o país informado é {@code BR}, único suportado no MVP
	 * (regra 6).
	 *
	 * @param value país informado
	 * @return sempre {@code "BR"} quando válido
	 * @throws DomainValidationException se o valor não for {@code BR}
	 *     (ignorando caixa e espaços)
	 */
	private static String normalizeCountry(String value) {
		if (value == null || !"BR".equals(value.trim().toUpperCase(Locale.ROOT))) {
			throw new DomainValidationException("Only country BR is supported");
		}
		return "BR";
	}

	/** Acessores simples de leitura do estado da entidade (campos documentados na Javadoc da classe). */
	public UUID id() { return id; }
	public UUID customerId() { return customerId; }
	public String label() { return label; }
	public String recipientName() { return recipientName; }
	public PostalCode postalCode() { return postalCode; }
	public String street() { return street; }
	public String number() { return number; }
	public String complement() { return complement; }
	public String neighborhood() { return neighborhood; }
	public String city() { return city; }
	public BrazilianState state() { return state; }
	public String country() { return country; }
	public boolean primary() { return primary; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
}
