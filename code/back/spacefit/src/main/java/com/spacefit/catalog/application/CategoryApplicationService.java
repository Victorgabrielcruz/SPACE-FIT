package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CategoryInput;
import com.spacefit.catalog.application.model.CategoryTreeView;
import com.spacefit.catalog.application.model.CategoryView;
import com.spacefit.catalog.application.model.CategoryProductCount;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.CatalogConflictException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Serviço de aplicação (caso de uso) responsável pelo CRUD, hierarquia (mover/reordenar) e
 * status (ativar/desativar) de categorias do módulo {@code catalog}. Coordena os ports
 * {@link CategoryRepository} (persistência de categorias), {@link ProductRepository} (para
 * validar dependências antes de desativar/excluir), {@link CatalogIdGenerator} (geração de
 * identificadores), {@link CatalogEventPublisher} (eventos de domínio) e
 * {@link CatalogSecurityContext} (auditoria e ator autenticado). Cada operação de mutação é
 * executada em uma única transação ({@code @Transactional}), garantindo atomicidade entre a
 * persistência da categoria e a publicação dos eventos correspondentes.
 */
public class CategoryApplicationService {

	private final CategoryRepository categories;
	private final ProductRepository products;
	private final CatalogIdGenerator ids;
	private final CatalogEventPublisher events;
	private final CatalogSecurityContext security;
	private final Clock clock;

	/**
	 * @param categories repositório de categorias
	 * @param products repositório usado para validar dependências de produtos
	 * @param ids gerador de identificadores do catálogo
	 * @param events publicador de eventos do catálogo
	 * @param security contexto de autorização e auditoria
	 * @param clock relógio usado nas mutações
	 */
	public CategoryApplicationService(CategoryRepository categories, ProductRepository products,
			CatalogIdGenerator ids, CatalogEventPublisher events, CatalogSecurityContext security, Clock clock) {
		this.categories = categories;
		this.products = products;
		this.ids = ids;
		this.events = events;
		this.security = security;
		this.clock = clock;
	}

	/**
	 * Cria uma nova categoria, opcionalmente associada a uma categoria pai, posicionando-a
	 * entre os irmãos existentes. A criação e a publicação do evento de mudança ocorrem na
	 * mesma transação.
	 *
	 * @param input dados da categoria a criar (nome, descrição, imagem e pai opcional)
	 * @return a visão da categoria criada
	 * @throws CatalogResourceNotFoundException se a categoria pai informada não existir
	 * @throws com.spacefit.catalog.domain.DomainValidationException se os dados informados
	 *         forem inválidos
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_CREATE)
	public CategoryView create(CategoryInput input) {
		Objects.requireNonNull(input, "Category input is required");
		Category parent = input.parentId() == null ? null : category(input.parentId());
		Category created = Category.create(ids.generate(), input.name(), input.description(),
				input.imageUrl(), input.imageAlt(), parent,
				categories.findSiblings(input.parentId()), clock.instant());
		Category saved = categories.save(created);
		events.categoriesChanged(saved.updatedAt());
		return view(saved);
	}

	/**
	 * Atualiza os dados de uma categoria existente, movendo-a para um novo pai quando
	 * necessário. Executado em uma única transação, garantindo que a atualização e o
	 * reposicionamento entre irmãos sejam atômicos.
	 *
	 * @param categoryId identificador da categoria a atualizar
	 * @param input novos dados da categoria (nome, descrição, imagem e pai)
	 * @return a visão da categoria atualizada
	 * @throws CatalogResourceNotFoundException se a categoria ou o novo pai não existirem
	 * @throws com.spacefit.catalog.domain.DomainValidationException se os dados informados
	 *         forem inválidos
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public CategoryView update(UUID categoryId, CategoryInput input) {
		Objects.requireNonNull(input, "Category input is required");
		Category category = categoryForUpdate(categoryId);
		if (!Objects.equals(category.parentId(), input.parentId())) {
			Category parent = input.parentId() == null ? null : category(input.parentId());
			category.updateAndMove(input.name(), input.description(), input.imageUrl(), input.imageAlt(), parent,
					categories.findSiblings(input.parentId()), clock.instant());
		} else {
			category.update(input.name(), input.description(), input.imageUrl(), input.imageAlt(),
					categories.findSiblings(category.parentId()), clock.instant());
		}
		Category saved = categories.save(category);
		events.categoriesChanged(saved.updatedAt());
		return view(saved);
	}

	/**
	 * Move uma categoria para um novo pai (ou para a raiz, se {@code parentId} for nulo),
	 * reposicionando-a entre os novos irmãos. Executado em uma única transação.
	 *
	 * @param categoryId identificador da categoria a mover
	 * @param parentId identificador do novo pai, ou {@code null} para mover para a raiz
	 * @return a visão da categoria após o movimento
	 * @throws CatalogResourceNotFoundException se a categoria ou o novo pai não existirem
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public CategoryView move(UUID categoryId, UUID parentId) {
		Category category = categoryForUpdate(categoryId);
		Category parent = parentId == null ? null : category(parentId);
		category.moveTo(parent, categories.findSiblings(parentId), clock.instant());
		Category saved = categories.save(category);
		events.categoriesChanged(saved.updatedAt());
		return view(saved);
	}

	/**
	 * Ativa ou desativa uma categoria. Ao desativar, verifica que não há subcategorias ativas
	 * nem produtos ativos vinculados. Executado em uma única transação, garantindo que a
	 * verificação de dependências e a mudança de status sejam atômicas.
	 *
	 * @param categoryId identificador da categoria
	 * @param active {@code true} para ativar, {@code false} para desativar
	 * @return a visão da categoria após a mudança de status
	 * @throws CatalogResourceNotFoundException se a categoria não existir
	 * @throws com.spacefit.catalog.domain.CatalogConflictException se a categoria possuir
	 *         subcategorias ou produtos ativos ao tentar desativá-la
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_STATUS_PERMISSION)
	public CategoryView setActive(UUID categoryId, boolean active) {
		Category category = categoryForUpdate(categoryId);
		if (active) {
			category.activate(clock.instant());
		} else {
			category.deactivate(categories.existsActiveChild(categoryId),
					products.existsActiveByCategoryId(categoryId), clock.instant());
		}
		Category saved = categories.save(category);
		events.categoriesChanged(saved.updatedAt());
		return view(saved);
	}

	/**
	 * Exclui uma categoria, desde que não possua subcategorias nem produtos associados.
	 * Executado em uma única transação, garantindo que a verificação de dependências e a
	 * exclusão sejam atômicas.
	 *
	 * @param categoryId identificador da categoria a excluir
	 * @throws CatalogResourceNotFoundException se a categoria não existir
	 * @throws com.spacefit.catalog.domain.CatalogConflictException se a categoria possuir
	 *         subcategorias ou produtos associados
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_DELETE)
	public void delete(UUID categoryId) {
		Category category = categoryForUpdate(categoryId);
		if (categories.existsChild(categoryId) || products.existsByCategoryId(categoryId)) {
			throw new CatalogConflictException(
					"The category has associated products or subcategories and cannot be deleted");
		}
		categories.delete(category);
		events.categoryDeleted(category.id(), security.requireActorId(), clock.instant());
	}

	/**
	 * Consulta uma categoria pelo identificador.
	 *
	 * @param categoryId identificador da categoria
	 * @return a visão da categoria encontrada
	 * @throws CatalogResourceNotFoundException se a categoria não existir
	 */
	@Transactional(readOnly = true)
	public CategoryView get(UUID categoryId) {
		return view(category(categoryId));
	}

	/**
	 * Lista as categorias em ordem hierárquica, opcionalmente restringindo a categorias
	 * publicamente visíveis.
	 *
	 * @param activeOnly {@code true} para retornar apenas categorias publicamente visíveis
	 * @return lista de visões de categoria em ordem hierárquica, com contagem de produtos
	 */
	@Transactional(readOnly = true)
	public List<CategoryView> list(boolean activeOnly) {
		List<Category> selected = categories.findAll().stream()
				.filter(category -> !activeOnly || category.publiclyVisible())
				.toList();
		Map<UUID, CategoryProductCount> counts = counts(selected);
		return hierarchyOrder(selected).stream()
				.map(category -> CategoryView.from(category,
						counts.getOrDefault(category.id(), CategoryProductCount.ZERO)))
				.toList();
	}

	/**
	 * Reordena as categorias irmãs sob um mesmo pai (ou na raiz), aplicando a nova ordem
	 * informada. Executado em uma única transação, garantindo que todas as posições sejam
	 * atualizadas atomicamente.
	 *
	 * @param parentId identificador do pai comum das categorias, ou {@code null} para a raiz
	 * @param orderedCategoryIds lista com todos os identificadores dos irmãos, na nova ordem
	 * @return lista de visões de categoria na nova ordem aplicada
	 * @throws com.spacefit.catalog.domain.CatalogConflictException se a lista não contiver
	 *         exatamente todos os irmãos, sem duplicatas ou ausências
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public List<CategoryView> reorder(UUID parentId, List<UUID> orderedCategoryIds) {
		Objects.requireNonNull(orderedCategoryIds, "Ordered category ids are required");
		List<Category> siblings = categories.findSiblings(parentId);
		Set<UUID> expected = siblings.stream().map(Category::id).collect(Collectors.toSet());
		Set<UUID> supplied = new HashSet<>(orderedCategoryIds);
		if (orderedCategoryIds.size() != siblings.size() || supplied.size() != orderedCategoryIds.size()
				|| !expected.equals(supplied)) {
			throw new CatalogConflictException("Category order must contain every sibling exactly once");
		}
		Map<UUID, Category> byId = siblings.stream().collect(Collectors.toMap(Category::id, category -> category));
		for (int index = 0; index < orderedCategoryIds.size(); index++) {
			byId.get(orderedCategoryIds.get(index)).reorder(index, clock.instant());
		}
		List<Category> saved = categories.saveAll(orderedCategoryIds.stream().map(byId::get).toList());
		events.categoriesChanged(clock.instant());
		Map<UUID, CategoryProductCount> counts = counts(saved);
		return saved.stream().sorted(categoryOrder())
				.map(category -> CategoryView.from(category,
						counts.getOrDefault(category.id(), CategoryProductCount.ZERO)))
				.toList();
	}

	/**
	 * Monta a árvore hierárquica completa de categorias, opcionalmente restringindo a
	 * categorias publicamente visíveis.
	 *
	 * @param activeOnly {@code true} para incluir apenas categorias publicamente visíveis
	 * @return lista de nós raiz da árvore de categorias, com seus filhos aninhados
	 */
	@Transactional(readOnly = true)
	public List<CategoryTreeView> tree(boolean activeOnly) {
		List<Category> selected = categories.findAll().stream()
				.filter(category -> !activeOnly || category.publiclyVisible())
				.toList();
		Map<UUID, List<Category>> children = selected.stream()
				.filter(category -> category.parentId() != null)
				.collect(Collectors.groupingBy(Category::parentId));
		return selected.stream().filter(category -> category.parentId() == null)
				.sorted(categoryOrder())
				.map(category -> treeNode(category, children)).toList();
	}

	/** Constrói recursivamente um nó da árvore de categorias e seus filhos ordenados. */
	private CategoryTreeView treeNode(Category category, Map<UUID, List<Category>> children) {
		List<CategoryTreeView> childViews = new ArrayList<>(children.getOrDefault(category.id(), List.of())
				.stream()
				.sorted(categoryOrder())
				.map(child -> treeNode(child, children)).toList());
		return new CategoryTreeView(category.id(), category.name(), category.active(), childViews);
	}

	/** Busca a categoria pelo id, sem bloqueio pessimista, lançando exceção se não existir. */
	private Category category(UUID id) {
		Objects.requireNonNull(id, "Category id is required");
		return categories.findById(id)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Category", id));
	}

	/** Busca a categoria pelo id com bloqueio pessimista para atualização, lançando exceção se não existir. */
	private Category categoryForUpdate(UUID id) {
		Objects.requireNonNull(id, "Category id is required");
		return categories.findByIdForUpdate(id)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Category", id));
	}

	/** Converte uma categoria de domínio para sua visão, incluindo a contagem de produtos. */
	private CategoryView view(Category category) {
		return CategoryView.from(category, counts(List.of(category)).getOrDefault(category.id(),
				CategoryProductCount.ZERO));
	}

	/** Obtém a contagem de produtos por categoria para as categorias informadas. */
	private Map<UUID, CategoryProductCount> counts(List<Category> selected) {
		if (selected.isEmpty()) return Map.of();
		Map<UUID, CategoryProductCount> result = products.countByCategoryIds(
				selected.stream().map(Category::id).toList());
		return result == null ? Map.of() : result;
	}

	/** Comparador de ordenação padrão de categorias: posição, nome normalizado e id. */
	private static Comparator<Category> categoryOrder() {
		return Comparator.comparingInt(Category::position)
				.thenComparing(Category::normalizedName)
				.thenComparing(Category::id);
	}

	/** Ordena as categorias selecionadas em ordem hierárquica (pai antes dos filhos). */
	private static List<Category> hierarchyOrder(List<Category> selected) {
		Map<UUID, List<Category>> children = selected.stream()
				.filter(category -> category.parentId() != null)
				.collect(Collectors.groupingBy(Category::parentId));
		List<Category> ordered = new ArrayList<>();
		selected.stream().filter(category -> category.parentId() == null).sorted(categoryOrder())
				.forEach(category -> appendHierarchy(category, children, ordered));
		return ordered;
	}

	/** Insere recursivamente a categoria e seus filhos ordenados na lista de saída. */
	private static void appendHierarchy(Category category, Map<UUID, List<Category>> children,
			List<Category> ordered) {
		ordered.add(category);
		children.getOrDefault(category.id(), List.of()).stream().sorted(categoryOrder())
				.forEach(child -> appendHierarchy(child, children, ordered));
	}
}
