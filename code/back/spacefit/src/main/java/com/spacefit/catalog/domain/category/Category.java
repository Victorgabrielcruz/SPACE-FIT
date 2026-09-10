package com.spacefit.catalog.domain.category;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.TextValues;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Entidade de domínio que representa um nó em uma hierarquia (árvore) de
 * categorias de produtos. Protege as invariantes de que a árvore não contém
 * ciclos, que nomes são únicos entre categorias irmãs (mesmo pai), e que uma
 * categoria só pode estar ativa (visível publicamente) se toda a cadeia de
 * ancestrais também estiver ativa.
 */
public final class Category {

	private final UUID id;
	private String name;
	private String normalizedName;
	private String description;
	private String imageUrl;
	private String imageAlt;
	private Category parent;
	private int position;
	private boolean active;
	private final Instant createdAt;
	private Instant updatedAt;

	/**
	 * Constrói e valida a categoria a partir de seus componentes, garantindo
	 * ausência de ciclos na hierarquia e consistência dos timestamps.
	 *
	 * @param id identificador da categoria
	 * @param name nome de exibição da categoria
	 * @param description descrição opcional
	 * @param imageUrl URL da imagem opcional
	 * @param imageAlt texto alternativo da imagem, obrigatório se houver imagem
	 * @param parent categoria pai, ou {@code null} se for categoria raiz
	 * @param position posição de ordenação entre os irmãos
	 * @param active indica se a categoria está ativa
	 * @param createdAt instante de criação
	 * @param updatedAt instante da última atualização
	 * @throws DomainValidationException se algum campo obrigatório for inválido
	 *         ou os timestamps forem inconsistentes
	 * @throws CategoryHierarchyException se a hierarquia resultante contiver um ciclo
	 */
	private Category(UUID id, String name, String description, String imageUrl, String imageAlt,
			Category parent, int position, boolean active,
			Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "Category id is required");
		setName(name);
		this.description = TextValues.optional(description, 500, "Category description");
		setImage(imageUrl, imageAlt);
		this.parent = parent;
		this.position = requirePosition(position);
		this.active = active;
		this.createdAt = Objects.requireNonNull(createdAt, "Category creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Category update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Category update timestamp cannot precede creation");
		}
		ensureAcyclic(parent);
	}

	/**
	 * Cria uma nova categoria ativa, sem imagem, posicionada após o último
	 * irmão existente.
	 *
	 * @param id identificador da nova categoria
	 * @param name nome de exibição
	 * @param description descrição opcional
	 * @param parent categoria pai, ou {@code null} se for categoria raiz
	 * @param siblings categorias irmãs existentes, usadas para validar unicidade e posição
	 * @param now instante de criação
	 * @return a nova categoria criada
	 * @throws DomainValidationException se os dados informados forem inválidos
	 * @throws CategoryHierarchyException se o pai informado não estiver ativo
	 * @throws DuplicateCategoryNameException se já existir um irmão com o mesmo nome
	 */
	public static Category create(UUID id, String name, String description, Category parent,
			Collection<Category> siblings, Instant now) {
		return create(id, name, description, null, null, parent, siblings, now);
	}

	/**
	 * Cria uma nova categoria ativa, posicionada após o último irmão existente.
	 *
	 * @param id identificador da nova categoria
	 * @param name nome de exibição
	 * @param description descrição opcional
	 * @param imageUrl URL da imagem opcional
	 * @param imageAlt texto alternativo da imagem, obrigatório se houver imagem
	 * @param parent categoria pai, ou {@code null} se for categoria raiz
	 * @param siblings categorias irmãs existentes, usadas para validar unicidade e posição
	 * @param now instante de criação
	 * @return a nova categoria criada
	 * @throws DomainValidationException se os dados informados forem inválidos
	 * @throws CategoryHierarchyException se o pai informado não estiver ativo
	 * @throws DuplicateCategoryNameException se já existir um irmão com o mesmo nome
	 */
	public static Category create(UUID id, String name, String description, String imageUrl,
			String imageAlt, Category parent, Collection<Category> siblings, Instant now) {
		requireActiveParent(parent);
		int position = siblings == null ? 0 : siblings.stream().filter(Objects::nonNull)
				.mapToInt(Category::position).max().orElse(-1) + 1;
		Category category = new Category(id, name, description, imageUrl, imageAlt,
				parent, position, true, now, now);
		category.requireUniqueAmong(siblings, parent);
		return category;
	}

	/**
	 * Reconstrói uma categoria existente a partir de dados persistidos, sem
	 * imagem, sem reaplicar regras de criação.
	 *
	 * @param id identificador da categoria
	 * @param name nome de exibição
	 * @param description descrição opcional
	 * @param parent categoria pai, ou {@code null} se for categoria raiz
	 * @param position posição de ordenação entre os irmãos
	 * @param active indica se a categoria está ativa
	 * @param createdAt instante de criação original
	 * @param updatedAt instante da última atualização
	 * @return a categoria reconstruída
	 * @throws DomainValidationException se os dados persistidos forem inconsistentes
	 * @throws CategoryHierarchyException se a hierarquia resultante contiver um ciclo
	 */
	public static Category restore(UUID id, String name, String description, Category parent,
			int position, boolean active, Instant createdAt, Instant updatedAt) {
		return restore(id, name, description, null, null, parent, position, active, createdAt, updatedAt);
	}

	/**
	 * Reconstrói uma categoria existente a partir de dados persistidos, sem
	 * reaplicar regras de criação.
	 *
	 * @param id identificador da categoria
	 * @param name nome de exibição
	 * @param description descrição opcional
	 * @param imageUrl URL da imagem opcional
	 * @param imageAlt texto alternativo da imagem
	 * @param parent categoria pai, ou {@code null} se for categoria raiz
	 * @param position posição de ordenação entre os irmãos
	 * @param active indica se a categoria está ativa
	 * @param createdAt instante de criação original
	 * @param updatedAt instante da última atualização
	 * @return a categoria reconstruída
	 * @throws DomainValidationException se os dados persistidos forem inconsistentes
	 * @throws CategoryHierarchyException se a hierarquia resultante contiver um ciclo
	 */
	public static Category restore(UUID id, String name, String description, String imageUrl,
			String imageAlt, Category parent, int position, boolean active,
			Instant createdAt, Instant updatedAt) {
		return new Category(id, name, description, imageUrl, imageAlt, parent, position,
				active, createdAt, updatedAt);
	}

	/**
	 * Reconstrói uma categoria existente a partir de dados persistidos, sem
	 * imagem e com posição padrão zero.
	 *
	 * @param id identificador da categoria
	 * @param name nome de exibição
	 * @param description descrição opcional
	 * @param parent categoria pai, ou {@code null} se for categoria raiz
	 * @param active indica se a categoria está ativa
	 * @param createdAt instante de criação original
	 * @param updatedAt instante da última atualização
	 * @return a categoria reconstruída
	 * @throws DomainValidationException se os dados persistidos forem inconsistentes
	 * @throws CategoryHierarchyException se a hierarquia resultante contiver um ciclo
	 */
	public static Category restore(UUID id, String name, String description, Category parent,
			boolean active, Instant createdAt, Instant updatedAt) {
		return restore(id, name, description, parent, 0, active, createdAt, updatedAt);
	}

	/**
	 * Atualiza nome e descrição da categoria, mantendo a imagem atual.
	 *
	 * @param name novo nome de exibição
	 * @param description nova descrição opcional
	 * @param siblings categorias irmãs existentes, usadas para validar unicidade do nome
	 * @param now instante da atualização
	 * @throws DomainValidationException se os dados informados forem inválidos
	 *         ou o instante retroceder
	 * @throws DuplicateCategoryNameException se já existir um irmão com o mesmo nome
	 */
	public void update(String name, String description, Collection<Category> siblings, Instant now) {
		update(name, description, imageUrl, imageAlt, siblings, now);
	}

	/**
	 * Atualiza nome, descrição e imagem da categoria.
	 *
	 * @param name novo nome de exibição
	 * @param description nova descrição opcional
	 * @param imageUrl nova URL de imagem opcional
	 * @param imageAlt novo texto alternativo da imagem
	 * @param siblings categorias irmãs existentes, usadas para validar unicidade do nome
	 * @param now instante da atualização
	 * @throws DomainValidationException se os dados informados forem inválidos
	 *         ou o instante retroceder
	 * @throws DuplicateCategoryNameException se já existir um irmão com o mesmo nome
	 */
	public void update(String name, String description, String imageUrl, String imageAlt,
			Collection<Category> siblings, Instant now) {
		String candidateName = normalizeDisplayName(name);
		String candidateKey = normalizeKey(candidateName);
		requireUniqueAmong(siblings, parent, candidateKey);
		requireMutationTime(now);
		this.name = candidateName;
		this.normalizedName = candidateKey;
		this.description = TextValues.optional(description, 500, "Category description");
		setImage(imageUrl, imageAlt);
		this.updatedAt = now;
	}

	/**
	 * Move a categoria para um novo pai, reposicionando-a após o último irmão
	 * de destino. Não faz nada se o novo pai for igual ao atual.
	 *
	 * @param newParent nova categoria pai, ou {@code null} para torná-la raiz
	 * @param destinationSiblings irmãos no destino, usados para validar unicidade e posição
	 * @param now instante da operação
	 * @throws CategoryHierarchyException se o novo pai criar um ciclo, ou se a
	 *         categoria estiver ativa e o novo pai não estiver ativo
	 * @throws DuplicateCategoryNameException se já existir um irmão com o mesmo nome no destino
	 * @throws DomainValidationException se o instante informado retroceder
	 */
	public void moveTo(Category newParent, Collection<Category> destinationSiblings, Instant now) {
		ensureAcyclic(newParent);
		if (active) {
			requireActiveParent(newParent);
		}
		requireUniqueAmong(destinationSiblings, newParent);
		if (Objects.equals(parentId(), newParent == null ? null : newParent.id())) {
			return;
		}
		requireMutationTime(now);
		this.parent = newParent;
		this.position = destinationSiblings.stream().filter(Objects::nonNull)
				.mapToInt(Category::position).max().orElse(-1) + 1;
		this.updatedAt = now;
	}

	/**
	 * Atualiza nome e descrição e move a categoria para um novo pai em uma
	 * única operação, mantendo a imagem atual.
	 *
	 * @param name novo nome de exibição
	 * @param description nova descrição opcional
	 * @param newParent nova categoria pai, ou {@code null} para torná-la raiz
	 * @param destinationSiblings irmãos no destino, usados para validar unicidade e posição
	 * @param now instante da operação
	 * @throws DomainValidationException se os dados informados forem inválidos
	 * @throws CategoryHierarchyException se o novo pai criar um ciclo, ou se a
	 *         categoria estiver ativa e o novo pai não estiver ativo
	 * @throws DuplicateCategoryNameException se já existir um irmão com o mesmo nome no destino
	 */
	public void updateAndMove(String name, String description, Category newParent,
			Collection<Category> destinationSiblings, Instant now) {
		updateAndMove(name, description, imageUrl, imageAlt, newParent, destinationSiblings, now);
	}

	/**
	 * Atualiza nome, descrição e imagem, e move a categoria para um novo pai
	 * em uma única operação atômica.
	 *
	 * @param name novo nome de exibição
	 * @param description nova descrição opcional
	 * @param imageUrl nova URL de imagem opcional
	 * @param imageAlt novo texto alternativo da imagem
	 * @param newParent nova categoria pai, ou {@code null} para torná-la raiz
	 * @param destinationSiblings irmãos no destino, usados para validar unicidade e posição
	 * @param now instante da operação
	 * @throws DomainValidationException se os dados informados forem inválidos
	 * @throws CategoryHierarchyException se o novo pai criar um ciclo, ou se a
	 *         categoria estiver ativa e o novo pai não estiver ativo
	 * @throws DuplicateCategoryNameException se já existir um irmão com o mesmo nome no destino
	 */
	public void updateAndMove(String name, String description, String imageUrl, String imageAlt,
			Category newParent, Collection<Category> destinationSiblings, Instant now) {
		String candidateName = normalizeDisplayName(name);
		String candidateKey = normalizeKey(candidateName);
		String candidateDescription = TextValues.optional(description, 500, "Category description");
		String candidateImageUrl = TextValues.optional(imageUrl, 2048, "Category image URL");
		String candidateImageAlt = validateImageAlt(candidateImageUrl, imageAlt);
		ensureAcyclic(newParent);
		if (active) {
			requireActiveParent(newParent);
		}
		requireUniqueAmong(destinationSiblings, newParent, candidateKey);
		requireMutationTime(now);
		this.name = candidateName;
		this.normalizedName = candidateKey;
		this.description = candidateDescription;
		this.imageUrl = candidateImageUrl;
		this.imageAlt = candidateImageAlt;
		this.parent = newParent;
		this.position = destinationSiblings.stream().filter(Objects::nonNull)
				.mapToInt(Category::position).max().orElse(-1) + 1;
		this.updatedAt = now;
	}

	/**
	 * Reordena a categoria para uma nova posição entre seus irmãos.
	 *
	 * @param position nova posição, não pode ser negativa
	 * @param now instante da operação
	 * @throws DomainValidationException se a posição for negativa ou o instante retroceder
	 */
	public void reorder(int position, Instant now) {
		int candidate = requirePosition(position);
		if (this.position == candidate) return;
		requireMutationTime(now);
		this.position = candidate;
		this.updatedAt = now;
	}

	/** Valida que a posição informada não é negativa. */
	private static int requirePosition(int value) {
		if (value < 0) throw new DomainValidationException("Category position cannot be negative");
		return value;
	}

	/**
	 * Ativa a categoria, exigindo que o pai (se houver) esteja ativo.
	 *
	 * @param now instante da operação
	 * @throws CategoryHierarchyException se o pai não estiver ativo
	 * @throws DomainValidationException se o instante informado retroceder
	 */
	public void activate(Instant now) {
		if (!active) {
			requireActiveParent(parent);
			requireMutationTime(now);
			active = true;
			updatedAt = now;
		}
	}

	/** Garante que o pai informado, quando existente, está publicamente visível. */
	private static void requireActiveParent(Category parent) {
		if (parent != null && !parent.publiclyVisible()) {
			throw new CategoryHierarchyException("Active category requires an active parent hierarchy");
		}
	}

	/**
	 * Desativa a categoria, desde que não possua filhos ou produtos ativos
	 * dependentes.
	 *
	 * @param hasActiveChildren indica se existem categorias filhas ativas
	 * @param hasActiveProducts indica se existem produtos ativos nesta categoria
	 * @param now instante da operação
	 * @throws CategoryHierarchyException se houver filhos ou produtos ativos dependentes
	 * @throws DomainValidationException se o instante informado retroceder
	 */
	public void deactivate(boolean hasActiveChildren, boolean hasActiveProducts, Instant now) {
		if (!active) {
			return;
		}
		if (hasActiveChildren || hasActiveProducts) {
			throw new CategoryHierarchyException("Category with active dependents cannot be deactivated");
		}
		requireMutationTime(now);
		active = false;
		updatedAt = now;
	}

	/**
	 * Indica se a categoria é visível publicamente, isto é, se ela e toda a
	 * cadeia de ancestrais estão ativas.
	 *
	 * @return {@code true} se a categoria e todos os seus ancestrais estiverem ativos
	 */
	public boolean publiclyVisible() {
		if (!active) {
			return false;
		}
		Set<UUID> visited = new HashSet<>();
		Category current = parent;
		while (current != null) {
			if (!visited.add(current.id) || !current.active) {
				return false;
			}
			current = current.parent;
		}
		return true;
	}

	/**
	 * Verifica se o nome normalizado desta categoria é igual ao nome candidato
	 * informado (normalizado internamente).
	 *
	 * @param candidate nome candidato a comparar
	 * @return {@code true} se os nomes normalizados forem iguais
	 */
	public boolean hasSameNormalizedName(String candidate) {
		return normalizedName.equals(normalizeKey(candidate));
	}

	/** Valida a unicidade do nome atual desta categoria entre os irmãos informados. */
	private void requireUniqueAmong(Collection<Category> siblings, Category expectedParent) {
		requireUniqueAmong(siblings, expectedParent, normalizedName);
	}

	/**
	 * Valida que nenhum outro irmão (mesmo pai esperado) possui o mesmo nome
	 * normalizado que o candidato informado.
	 */
	private void requireUniqueAmong(Collection<Category> siblings, Category expectedParent, String candidateKey) {
		if (siblings == null) {
			throw new DomainValidationException("Category siblings are required for uniqueness validation");
		}
		UUID expectedParentId = expectedParent == null ? null : expectedParent.id;
		boolean duplicate = siblings.stream()
				.filter(Objects::nonNull)
				.filter(category -> !id.equals(category.id))
				.filter(category -> Objects.equals(category.parentId(), expectedParentId))
				.anyMatch(category -> category.normalizedName.equals(candidateKey));
		if (duplicate) {
			throw new DuplicateCategoryNameException();
		}
	}

	/** Garante que o pai candidato não cria um ciclo na hierarquia (não é a própria categoria nem um descendente). */
	private void ensureAcyclic(Category candidateParent) {
		Set<UUID> visited = new HashSet<>();
		Category current = candidateParent;
		while (current != null) {
			if (id.equals(current.id) || !visited.add(current.id)) {
				throw new CategoryHierarchyException("Category hierarchy cannot contain cycles");
			}
			current = current.parent;
		}
	}

	/** Define o nome de exibição e sua chave normalizada correspondente. */
	private void setName(String value) {
		this.name = normalizeDisplayName(value);
		this.normalizedName = normalizeKey(name);
	}

	/** Define a imagem e o texto alternativo, validando sua consistência mútua. */
	private void setImage(String imageUrl, String imageAlt) {
		String candidateUrl = TextValues.optional(imageUrl, 2048, "Category image URL");
		this.imageUrl = candidateUrl;
		this.imageAlt = validateImageAlt(candidateUrl, imageAlt);
	}

	/** Valida que a URL de imagem e o texto alternativo são informados em conjunto ou ambos ausentes. */
	private static String validateImageAlt(String imageUrl, String imageAlt) {
		String normalizedAlt = TextValues.optional(imageAlt, 180, "Category image alt text");
		if (imageUrl == null && normalizedAlt != null) {
			throw new DomainValidationException("Category image alt text requires an image");
		}
		if (imageUrl != null && normalizedAlt == null) {
			throw new DomainValidationException("Category image requires alt text");
		}
		return normalizedAlt;
	}

	/** Normaliza o nome de exibição, validando presença e tamanho máximo. */
	private static String normalizeDisplayName(String value) {
		return TextValues.required(value, 120, "Category name");
	}

	/** Calcula a chave de comparação de nome (nome normalizado em minúsculas) usada para unicidade. */
	private static String normalizeKey(String value) {
		return normalizeDisplayName(value).toLowerCase(Locale.ROOT);
	}

	/** Garante que o instante informado não retrocede em relação à última atualização da categoria. */
	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Category update timestamp cannot move backwards");
		}
	}

	/** Retorna o identificador da categoria. */
	public UUID id() { return id; }
	/** Retorna o nome de exibição da categoria. */
	public String name() { return name; }
	/** Retorna a chave de nome normalizada usada para comparação de unicidade. */
	public String normalizedName() { return normalizedName; }
	/** Retorna a descrição da categoria, ou {@code null} se não houver. */
	public String description() { return description; }
	/** Retorna a URL da imagem da categoria, ou {@code null} se não houver. */
	public String imageUrl() { return imageUrl; }
	/** Retorna o texto alternativo da imagem, ou {@code null} se não houver. */
	public String imageAlt() { return imageAlt; }
	/** Retorna a categoria pai, ou {@code null} se for categoria raiz. */
	public Category parent() { return parent; }
	/** Retorna o identificador da categoria pai, ou {@code null} se for categoria raiz. */
	public UUID parentId() { return parent == null ? null : parent.id; }
	/** Retorna a posição de ordenação da categoria entre seus irmãos. */
	public int position() { return position; }
	/** Retorna se a categoria está ativa. */
	public boolean active() { return active; }
	/** Retorna o instante de criação da categoria. */
	public Instant createdAt() { return createdAt; }
	/** Retorna o instante da última atualização da categoria. */
	public Instant updatedAt() { return updatedAt; }
}
