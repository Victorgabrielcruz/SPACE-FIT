package com.spacefit.customer.domain.customer;

import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import com.spacefit.customer.domain.address.AddressOwnershipException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Agregado raiz que representa o perfil comercial de um cliente da
 * plataforma.
 *
 * <p>Customer é vinculado ao usuário autenticado do módulo Identity através
 * de {@code userId}, um identificador externo único (regra 1: "Um userId
 * corresponde a no máximo um Customer") mantido propositalmente sem
 * relacionamento JPA/FK com a tabela de User, preservando a separação entre
 * os módulos: Identity autentica, Customer representa a pessoa cliente no
 * negócio. O módulo Customer nunca importa tipos do Identity.</p>
 *
 * <p>Encapsula as invariantes de negócio do domínio: nome obrigatório e
 * normalizado (regra 2), bloqueio de checkout quando inativo (regra 3),
 * gestão da coleção de {@link Address} pertencentes exclusivamente a este
 * Customer (regra 4) e no máximo um endereço principal por vez (regra 7),
 * incluindo a promoção automática do primeiro endereço cadastrado (regra 8)
 * e a promoção do endereço remanescente mais antigo ao remover o principal
 * (regra 9). Instâncias são construídas apenas via {@link #create} (novo
 * cliente) ou {@link #restore} (reidratação a partir da persistência),
 * nunca diretamente pelo construtor.</p>
 */
public final class Customer {

	private final UUID id;
	private final UUID userId;
	private String fullName;
	private PhoneNumber phone;
	private boolean active;
	private final Instant createdAt;
	private Instant updatedAt;
	private long version;
	private final List<Address> addresses;

	private Customer(UUID id, UUID userId, String fullName, PhoneNumber phone, boolean active,
			Instant createdAt, Instant updatedAt, long version, List<Address> addresses) {
		this.id = Objects.requireNonNull(id, "Customer id is required");
		this.userId = Objects.requireNonNull(userId, "Customer user id is required");
		this.fullName = normalizeFullName(fullName);
		this.phone = phone;
		this.active = active;
		this.createdAt = Objects.requireNonNull(createdAt, "Customer creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Customer update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Customer update timestamp cannot precede creation");
		}
		if (version < 0) {
			throw new DomainValidationException("Customer version cannot be negative");
		}
		this.version = version;
		this.addresses = validateAddresses(addresses);
	}

	/**
	 * Cria um novo Customer ativo, sem endereços, como resultado do cadastro
	 * inicial (por exemplo, disparado pelo consumo idempotente do evento
	 * {@code identity.customer-registration-requested}).
	 *
	 * @param id identificador comercial gerado para o novo Customer
	 * @param userId identificador externo único do usuário no Identity
	 * @param fullName nome completo do cliente
	 * @param phone telefone de contato normalizado, ou {@code null} quando
	 *     não informado no cadastro inicial
	 * @param now instante atual, usado como {@code createdAt}/{@code updatedAt}
	 * @return o novo agregado {@link Customer}, ativo e sem versão
	 * @throws DomainValidationException se o nome for inválido
	 */
	public static Customer create(UUID id, UUID userId, String fullName, PhoneNumber phone, Instant now) {
		return new Customer(id, userId, fullName, phone, true, now, now, 0, List.of());
	}

	/**
	 * Reconstrói um Customer existente a partir dos dados persistidos,
	 * revalidando todas as invariantes do agregado, incluindo as de seus
	 * endereços.
	 *
	 * @param id identificador comercial do Customer
	 * @param userId identificador externo único do usuário no Identity
	 * @param fullName nome completo persistido
	 * @param phone telefone persistido, ou {@code null} se ausente
	 * @param active indica se o Customer está ativo para checkout
	 * @param createdAt instante de criação original
	 * @param updatedAt instante da última atualização
	 * @param version versão usada para controle de optimistic locking
	 * @param addresses endereços atualmente associados ao Customer
	 * @return o agregado {@link Customer} reidratado
	 * @throws DomainValidationException se qualquer invariante do Customer
	 *     ou de seus endereços for violada
	 */
	public static Customer restore(UUID id, UUID userId, String fullName, PhoneNumber phone,
			boolean active, Instant createdAt, Instant updatedAt, long version, List<Address> addresses) {
		return new Customer(id, userId, fullName, phone, active, createdAt, updatedAt, version, addresses);
	}

	/**
	 * Atualiza o nome completo e/ou telefone do Customer, marcando
	 * {@code updatedAt} apenas quando algum valor efetivamente mudou.
	 *
	 * @param fullName novo nome completo
	 * @param phone novo telefone normalizado, ou {@code null} para remover
	 * @param now instante atual da mutação
	 * @throws DomainValidationException se o nome for inválido ou se
	 *     {@code now} retroceder em relação a {@code updatedAt}
	 */
	public void updateProfile(String fullName, PhoneNumber phone, Instant now) {
		String normalizedName = normalizeFullName(fullName);
		if (!this.fullName.equals(normalizedName) || !Objects.equals(this.phone, phone)) {
			requireMutationTime(now);
			this.fullName = normalizedName;
			this.phone = phone;
			this.updatedAt = now;
		}
	}

	/**
	 * Reativa o Customer, permitindo novamente a realização de checkout.
	 *
	 * @param now instante atual da mutação
	 * @throws DomainValidationException se {@code now} retroceder em relação
	 *     a {@code updatedAt}
	 */
	public void activate(Instant now) {
		if (!active) {
			requireMutationTime(now);
			active = true;
			updatedAt = now;
		}
	}

	/**
	 * Desativa comercialmente o Customer, impedindo checkout enquanto
	 * permanecer neste estado. Não remove nem afeta o User correspondente no
	 * Identity; a coordenação entre os dois status é um caso administrativo
	 * futuro.
	 *
	 * @param now instante atual da mutação
	 * @throws DomainValidationException se {@code now} retroceder em relação
	 *     a {@code updatedAt}
	 */
	public void deactivate(Instant now) {
		if (active) {
			requireMutationTime(now);
			active = false;
			updatedAt = now;
		}
	}

	/**
	 * Garante que o Customer está ativo antes de prosseguir com o checkout
	 * (regra 3).
	 *
	 * @throws InactiveCustomerException se o Customer estiver inativo
	 */
	public void requireActiveForCheckout() {
		if (!active) {
			throw new InactiveCustomerException();
		}
	}

	/**
	 * Adiciona um novo endereço ao Customer, opcionalmente promovendo-o a
	 * principal.
	 *
	 * <p>O endereço é promovido a principal quando {@code makePrimary} é
	 * verdadeiro, quando já chega marcado como principal, ou quando é o
	 * primeiro endereço do Customer (regra 8: promoção automática do
	 * primeiro endereço). Nesse caso, qualquer endereço principal anterior é
	 * despromovido antes da promoção do novo, preservando a regra 7 (no
	 * máximo um endereço principal).</p>
	 *
	 * @param address endereço a ser adicionado; deve pertencer a este Customer
	 * @param makePrimary indica se o endereço deve ser explicitamente
	 *     promovido a principal
	 * @param now instante atual da mutação
	 * @throws AddressOwnershipException se o endereço não pertencer a este
	 *     Customer
	 * @throws DomainValidationException se o endereço já estiver registrado
	 *     ou se {@code now} retroceder em relação a algum timestamp existente
	 */
	public void addAddress(Address address, boolean makePrimary, Instant now) {
		Objects.requireNonNull(address, "Address is required");
		if (!id.equals(address.customerId())) {
			throw new AddressOwnershipException();
		}
		if (addresses.stream().anyMatch(existing -> existing.id().equals(address.id()))) {
			throw new DomainValidationException("Address id is already registered for the customer");
		}
		boolean promote = addresses.isEmpty() || makePrimary || address.primary();
		requireMutationTime(now);
		if (promote) {
			requireAddressMutationTimes(now, addresses);
			requireAddressMutationTimes(now, List.of(address));
		}
		if (promote) {
			addresses.forEach(existing -> existing.clearPrimary(now));
			address.markPrimary(now);
		}
		addresses.add(address);
		touch(now);
	}

	/**
	 * Adiciona um novo endereço ao Customer sem forçar promoção explícita a
	 * principal (a promoção automática do primeiro endereço, regra 8, ainda
	 * se aplica).
	 *
	 * @param address endereço a ser adicionado; deve pertencer a este Customer
	 * @param now instante atual da mutação
	 * @throws AddressOwnershipException se o endereço não pertencer a este
	 *     Customer
	 * @throws DomainValidationException se o endereço já estiver registrado
	 *     ou se {@code now} retroceder em relação a algum timestamp existente
	 */
	public void addAddress(Address address, Instant now) {
		addAddress(address, false, now);
	}

	/**
	 * Define um endereço já existente como principal, despromovendo qualquer
	 * outro endereço marcado como principal (regra 7).
	 *
	 * @param addressId identificador do endereço a se tornar principal
	 * @param now instante atual da mutação
	 * @throws AddressNotFoundException se o endereço não existir no Customer
	 * @throws DomainValidationException se {@code now} retroceder em relação
	 *     a algum timestamp existente
	 */
	public void setPrimaryAddress(UUID addressId, Instant now) {
		Address selected = address(addressId);
		if (selected.primary()) {
			return;
		}
		requireMutationTime(now);
		requireAddressMutationTimes(now, addresses);
		addresses.forEach(existing -> {
			if (!existing.id().equals(addressId)) {
				existing.clearPrimary(now);
			}
		});
		selected.markPrimary(now);
		touch(now);
	}

	/**
	 * Remove um endereço do Customer. Se o endereço removido era o
	 * principal e restarem outros endereços, promove automaticamente o mais
	 * antigo entre os remanescentes (regra 9); caso não reste nenhum, o
	 * Customer fica sem endereço principal.
	 *
	 * @param addressId identificador do endereço a remover
	 * @param now instante atual da mutação
	 * @return o endereço removido
	 * @throws AddressNotFoundException se o endereço não existir no Customer
	 * @throws DomainValidationException se {@code now} retroceder em relação
	 *     a algum timestamp existente
	 */
	public Address removeAddress(UUID addressId, Instant now) {
		Address removed = address(addressId);
		requireMutationTime(now);
		if (removed.primary() && addresses.size() > 1) {
			requireAddressMutationTimes(now, addresses);
		}
		addresses.remove(removed);
		if (removed.primary() && !addresses.isEmpty()) {
			addresses.stream()
					.min(Comparator.comparing(Address::createdAt).thenComparing(address -> address.id().toString()))
					.orElseThrow()
					.markPrimary(now);
		}
		touch(now);
		return removed;
	}

	/**
	 * Busca um endereço pertencente a este Customer pelo seu identificador
	 * (regra 5: Customer só acessa seus próprios endereços).
	 *
	 * @param addressId identificador do endereço procurado
	 * @return o {@link Address} correspondente
	 * @throws AddressNotFoundException se nenhum endereço com esse
	 *     identificador existir neste Customer
	 */
	public Address address(UUID addressId) {
		Objects.requireNonNull(addressId, "Address id is required");
		return addresses.stream().filter(address -> address.id().equals(addressId)).findFirst()
				.orElseThrow(() -> new AddressNotFoundException(addressId));
	}

	/**
	 * Obtém o snapshot imutável de um endereço para uso no checkout,
	 * validando previamente que o Customer está ativo (regra 3, regra 10:
	 * o snapshot não é afetado por alterações futuras do endereço original).
	 *
	 * @param addressId identificador do endereço a ser usado no checkout
	 * @return o {@link com.spacefit.customer.AddressSnapshot} correspondente
	 * @throws InactiveCustomerException se o Customer estiver inativo
	 * @throws AddressNotFoundException se o endereço não existir no Customer
	 */
	public AddressSnapshot addressSnapshotForCheckout(UUID addressId) {
		requireActiveForCheckout();
		return address(addressId).snapshot();
	}

	/**
	 * Revalida as invariantes da coleção de endereços ao reidratar o
	 * Customer: ownership de cada endereço, ausência de ids duplicados e no
	 * máximo um endereço principal (regra 7).
	 *
	 * @param addresses endereços a validar
	 * @return cópia mutável da lista validada
	 * @throws DomainValidationException se a lista for nula, contiver nulos,
	 *     ids duplicados ou mais de um endereço principal
	 * @throws AddressOwnershipException se algum endereço não pertencer a
	 *     este Customer
	 */
	private ArrayList<Address> validateAddresses(List<Address> addresses) {
		if (addresses == null) {
			throw new DomainValidationException("Customer addresses are required");
		}
		ArrayList<Address> copy = new ArrayList<>(addresses);
		if (copy.contains(null)) {
			throw new DomainValidationException("Customer addresses cannot contain null");
		}
		Set<UUID> ids = new HashSet<>();
		for (Address address : copy) {
			if (!id.equals(address.customerId())) {
				throw new AddressOwnershipException();
			}
			if (!ids.add(address.id())) {
				throw new DomainValidationException("Customer cannot contain duplicate address ids");
			}
		}
		if (copy.stream().filter(Address::primary).count() > 1) {
			throw new DomainValidationException("Customer cannot have more than one primary address");
		}
		return copy;
	}

	/**
	 * Normaliza (trim) e valida o nome completo do Customer (regra 2).
	 *
	 * @param value nome completo bruto
	 * @return o nome normalizado
	 * @throws DomainValidationException se o nome for nulo, vazio ou fora do
	 *     intervalo de 2 a 160 caracteres
	 */
	private static String normalizeFullName(String value) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Customer full name is required");
		}
		String normalized = value.trim();
		if (normalized.length() < 2 || normalized.length() > 160) {
			throw new DomainValidationException("Customer full name must contain between 2 and 160 characters");
		}
		return normalized;
	}

	/**
	 * Atualiza {@code updatedAt} garantindo que o instante informado não
	 * retroceda em relação ao valor atual.
	 *
	 * @param now instante atual da mutação
	 */
	private void touch(Instant now) {
		requireMutationTime(now);
		updatedAt = now;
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
			throw new DomainValidationException("Customer update timestamp cannot move backwards");
		}
	}

	/**
	 * Garante que o instante informado não retrocede em relação ao
	 * {@code updatedAt} de nenhum dos endereços informados, evitando
	 * inconsistência temporal ao promover/despromover endereços principais.
	 *
	 * @param now instante atual da mutação
	 * @param addresses endereços cujos timestamps serão verificados
	 * @throws DomainValidationException se {@code now} retroceder em relação
	 *     a algum endereço
	 */
	private static void requireAddressMutationTimes(Instant now, List<Address> addresses) {
		for (Address address : addresses) {
			if (now.isBefore(address.updatedAt())) {
				throw new DomainValidationException("Address update timestamp cannot move backwards");
			}
		}
	}

	/** Acessores simples de leitura do estado do agregado (campos documentados na Javadoc da classe). */
	public UUID id() { return id; }
	public UUID userId() { return userId; }
	public String fullName() { return fullName; }
	public PhoneNumber phone() { return phone; }
	public boolean active() { return active; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public long version() { return version; }
	public List<Address> addresses() { return List.copyOf(addresses); }
}
