package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.BrazilianState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entidade JPA package-private mapeada para a tabela {@code customer.address},
 * espelhando o objeto de domínio {@link Address}.
 *
 * <p>A conversão entre esta entidade e o domínio é feita por
 * {@code CustomerPersistenceMapper}; esta classe nunca é exposta fora de
 * {@code infrastructure.persistence}.</p>
 */
@Entity
@Table(name = "address", schema = "customer")
class AddressEntity {

	@Id
	private UUID id;

	@Column(name = "customer_id", nullable = false, updatable = false)
	private UUID customerId;

	@Column(name = "label", length = 60)
	private String label;

	@Column(name = "recipient_name", nullable = false, length = 160)
	private String recipientName;

	@Column(name = "postal_code", nullable = false, length = 8)
	private String postalCode;

	@Column(name = "street", nullable = false, length = 160)
	private String street;

	@Column(name = "number", nullable = false, length = 30)
	private String number;

	@Column(name = "complement", length = 120)
	private String complement;

	@Column(name = "neighborhood", nullable = false, length = 100)
	private String neighborhood;

	@Column(name = "city", nullable = false, length = 100)
	private String city;

	@Enumerated(EnumType.STRING)
	@Column(name = "state", nullable = false, length = 2)
	private BrazilianState state;

	@Column(name = "country", nullable = false, length = 2)
	private String country;

	@Column(name = "is_primary", nullable = false)
	private boolean primary;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	/** Construtor exigido pelo JPA; não deve ser usado diretamente pelo código da aplicação. */
	protected AddressEntity() {
	}

	/**
	 * Cria uma nova entidade a partir de um {@link Address} de domínio.
	 *
	 * @param address endereço de domínio de origem
	 */
	AddressEntity(Address address) {
		this.id = address.id();
		this.customerId = address.customerId();
		apply(address);
	}

	/**
	 * Copia os campos mutáveis do domínio para esta entidade, preservando o
	 * {@code customerId} original.
	 *
	 * @param address endereço de domínio com os dados atualizados
	 * @throws IllegalArgumentException se {@code address} pertencer a um
	 *     {@code customerId} diferente do já persistido
	 */
	void apply(Address address) {
		if (!customerId.equals(address.customerId())) {
			throw new IllegalArgumentException("Address ownership cannot be changed");
		}
		this.label = address.label();
		this.recipientName = address.recipientName();
		this.postalCode = address.postalCode().value();
		this.street = address.street();
		this.number = address.number();
		this.complement = address.complement();
		this.neighborhood = address.neighborhood();
		this.city = address.city();
		this.state = address.state();
		this.country = address.country();
		this.primary = address.primary();
		this.createdAt = address.createdAt();
		this.updatedAt = address.updatedAt();
	}

	/** Acessores simples de leitura dos campos persistidos. */
	UUID id() { return id; }
	UUID customerId() { return customerId; }
	String label() { return label; }
	String recipientName() { return recipientName; }
	String postalCode() { return postalCode; }
	String street() { return street; }
	String number() { return number; }
	String complement() { return complement; }
	String neighborhood() { return neighborhood; }
	String city() { return city; }
	BrazilianState state() { return state; }
	String country() { return country; }
	boolean primary() { return primary; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
}
