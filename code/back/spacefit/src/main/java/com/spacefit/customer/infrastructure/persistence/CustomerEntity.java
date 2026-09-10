package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.domain.customer.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

/**
 * Entidade JPA package-private mapeada para a tabela {@code customer.customer},
 * espelhando o agregado de domínio {@link Customer}.
 *
 * <p>Não mantém relacionamento JPA/FK com a tabela de User do Identity;
 * {@code userId} é apenas um identificador externo único, preservando a
 * separação entre módulos (regra 1). A conversão entre esta entidade e o
 * domínio é feita por {@code CustomerPersistenceMapper}; esta classe nunca é
 * exposta fora de {@code infrastructure.persistence}.</p>
 */
@Entity
@Table(name = "customer", schema = "customer")
class CustomerEntity {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false, unique = true)
	private UUID userId;

	@Column(name = "full_name", nullable = false, length = 160)
	private String fullName;

	@Column(name = "phone", length = 16)
	private String phone;

	@Column(name = "active", nullable = false)
	private boolean active;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	/** Construtor exigido pelo JPA; não deve ser usado diretamente pelo código da aplicação. */
	protected CustomerEntity() {
	}

	/**
	 * Cria uma nova entidade a partir de um {@link Customer} de domínio.
	 *
	 * @param customer cliente de domínio de origem
	 */
	CustomerEntity(Customer customer) {
		this.id = customer.id();
		this.version = customer.version();
		apply(customer);
	}

	/**
	 * Copia os campos mutáveis do domínio para esta entidade.
	 *
	 * @param customer cliente de domínio com os dados atualizados
	 */
	void apply(Customer customer) {
		this.userId = customer.userId();
		this.fullName = customer.fullName();
		this.phone = customer.phone() == null ? null : customer.phone().value();
		this.active = customer.active();
		this.createdAt = customer.createdAt();
		this.updatedAt = customer.updatedAt();
	}

	/** Acessores simples de leitura dos campos persistidos. */
	UUID id() { return id; }
	UUID userId() { return userId; }
	String fullName() { return fullName; }
	String phone() { return phone; }
	boolean active() { return active; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
	long version() { return version; }
}
