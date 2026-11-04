package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.MovementSearchCriteria;
import com.spacefit.catalog.application.model.MovementView;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.model.StockView;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.CatalogConflictException;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockMovementType;
import com.spacefit.catalog.domain.stock.StockReference;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Clock;
import java.util.List;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de aplicação responsável pelos movimentos manuais de estoque do módulo
 * {@code catalog}: entradas, saídas manuais, danos, ajustes de quantidade e
 * atualização do estoque mínimo, além de consultas de estoque e histórico de movimentos.
 * Coordena os ports {@link StockRepository} (bloqueio pessimista e persistência de estoque),
 * {@link StockMovementRepository} (persistência e idempotência dos movimentos),
 * {@link CatalogIdGenerator}, {@link CatalogEventPublisher} e {@link CatalogSecurityContext}
 * (ator autenticado e auditoria). Toda operação de mutação é executada em uma única transação
 * e é idempotente por identificador de requisição ({@code requestId}): reenvios com o mesmo
 * id retornam o movimento já registrado, desde que os dados coincidam, evitando duplicação de
 * movimentos de estoque.
 */
public class InventoryApplicationService {

	private final StockRepository stocks;
	private final StockMovementRepository movements;
	private final CatalogIdGenerator ids;
	private final CatalogEventPublisher events;
	private final CatalogSecurityContext security;
	private final Clock clock;

	/**
	 * @param stocks repositório de saldos
	 * @param movements repositório do histórico de movimentações
	 * @param ids gerador de identificadores do catálogo
	 * @param events publicador de eventos do catálogo
	 * @param security contexto de autorização e auditoria
	 * @param clock relógio usado nas mutações
	 */
	public InventoryApplicationService(StockRepository stocks, StockMovementRepository movements,
			CatalogIdGenerator ids, CatalogEventPublisher events, CatalogSecurityContext security, Clock clock) {
		this.stocks = stocks;
		this.movements = movements;
		this.ids = ids;
		this.events = events;
		this.security = security;
		this.clock = clock;
	}

	/**
     * Registra um movimento manual de estoque (entrada, saída manual ou dano)
	 * gerando um novo identificador de requisição, delegando a
	 * {@link #record(UUID, java.time.Instant, UUID, StockMovementType, long, String, UUID, String)}.
	 *
	 * @param variantId identificador da variante afetada
     * @param type tipo do movimento administrativo; efeitos causais são recusados
	 * @param amount quantidade movimentada
	 * @param referenceType tipo da referência externa associada ao movimento, ou {@code null}
	 * @param referenceId identificador da referência externa associada ao movimento, ou
	 *        {@code null}
	 * @param reason motivo do movimento
	 * @return a visão do movimento registrado
	 * @throws CatalogResourceNotFoundException se a variante/estoque não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_ADMIN_MOVEMENT_PERMISSION)
	public MovementView record(UUID variantId, StockMovementType type, long amount,
			String referenceType, UUID referenceId, String reason) {
		return record(ids.generate(), null, variantId, type, amount, referenceType, referenceId, reason);
	}

	/**
	 * Registra um movimento manual de estoque de forma idempotente por {@code requestId}: se
	 * já existir um movimento com o mesmo id, o mesmo é retornado (após validar que os dados
	 * coincidem) em vez de duplicar a operação. Executado em uma única transação, garantindo
	 * que a atualização do estoque, a persistência do movimento e a publicação do evento sejam
	 * atômicas.
	 *
	 * @param requestId identificador idempotente da requisição de movimento
	 * @param expectedUpdatedAt momento esperado da última atualização do estoque, para
	 *        controle de concorrência otimista; pode ser {@code null} para ignorar a checagem
	 * @param variantId identificador da variante afetada
     * @param type tipo do movimento administrativo; efeitos causais são recusados
	 * @param amount quantidade movimentada
	 * @param referenceType tipo da referência externa associada ao movimento, ou {@code null}
	 * @param referenceId identificador da referência externa associada ao movimento, ou
	 *        {@code null}
	 * @param reason motivo do movimento
	 * @return a visão do movimento registrado (novo ou já existente)
	 * @throws com.spacefit.catalog.domain.DomainValidationException se o tipo informado não for
	 *         suportado por esta operação, ou se a referência for inconsistente
	 * @throws com.spacefit.catalog.domain.CatalogConflictException se o {@code requestId} já
	 *         tiver sido usado com dados diferentes, ou se o estoque tiver sido alterado desde
	 *         que foi carregado
	 * @throws CatalogResourceNotFoundException se a variante/estoque não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_ADMIN_MOVEMENT_PERMISSION)
	public MovementView record(UUID requestId, java.time.Instant expectedUpdatedAt, UUID variantId,
			StockMovementType type, long amount, String referenceType, UUID referenceId, String reason) {
		Objects.requireNonNull(requestId, "Movement request id is required");
		Objects.requireNonNull(type, "Movement type is required");
        // Deny before idempotent replay as well as before any stock lookup/mutation.
        if (type.isProtectedEffect()) throw new DomainValidationException(
                "Causal movement requires its dedicated business operation");
		StockReference reference = optionalReference(referenceType, referenceId);
		var previous = movements.findById(requestId);
		if (previous.isPresent()) {
			return MovementView.from(requireSameRequest(previous.get(), variantId, type, amount,
					reference, reason));
		}
		UUID actorId = security.requireActorId();
		Stock stock = stockForUpdate(variantId);
		previous = movements.findById(requestId);
		if (previous.isPresent()) {
			return MovementView.from(requireSameRequest(previous.get(), variantId, type, amount,
					reference, reason));
		}
		requireCurrent(stock, expectedUpdatedAt);
		StockMovement movement = switch (type) {
			case ENTRY -> stock.entry(requestId, amount, reason, actorId, clock.instant());
			case MANUAL_EXIT -> stock.manualExit(requestId, amount, reason, actorId, clock.instant());
			case DAMAGE -> stock.recordDamage(requestId, amount, reason, actorId, clock.instant());
			default -> throw new DomainValidationException(
					"Movement type must be executed by its dedicated business operation");
		};
		Stock savedStock = stocks.save(stock);
		StockMovement savedMovement = movements.save(movement);
		events.stockChanged(savedStock, savedMovement);
		return MovementView.from(savedMovement);
	}

	/**
	 * Ajusta a quantidade de estoque de uma variante para um valor alvo, gerando um novo
	 * identificador de requisição, delegando a
	 * {@link #adjust(UUID, java.time.Instant, UUID, long, String)}.
	 *
	 * @param variantId identificador da variante afetada
	 * @param targetQuantity nova quantidade alvo do estoque
	 * @param reason motivo do ajuste
	 * @return a visão do movimento de ajuste registrado
	 * @throws CatalogResourceNotFoundException se a variante/estoque não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_STOCK_ADJUST)
	public MovementView adjust(UUID variantId, long targetQuantity, String reason) {
		return adjust(ids.generate(), null, variantId, targetQuantity, reason);
	}

	/**
	 * Ajusta a quantidade de estoque de uma variante para um valor alvo, de forma idempotente
	 * por {@code requestId}. Executado em uma única transação, garantindo que a atualização do
	 * estoque, a persistência do movimento, a publicação do evento e o registro de auditoria
	 * sejam atômicos.
	 *
	 * @param requestId identificador idempotente da requisição de ajuste
	 * @param expectedUpdatedAt momento esperado da última atualização do estoque, para
	 *        controle de concorrência otimista; pode ser {@code null} para ignorar a checagem
	 * @param variantId identificador da variante afetada
	 * @param targetQuantity nova quantidade alvo do estoque
	 * @param reason motivo do ajuste
	 * @return a visão do movimento de ajuste registrado (novo ou já existente)
	 * @throws com.spacefit.catalog.domain.CatalogConflictException se o {@code requestId} já
	 *         tiver sido usado com dados diferentes, ou se o estoque tiver sido alterado desde
	 *         que foi carregado
	 * @throws CatalogResourceNotFoundException se a variante/estoque não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_STOCK_ADJUST)
	public MovementView adjust(UUID requestId, java.time.Instant expectedUpdatedAt, UUID variantId,
			long targetQuantity, String reason) {
		Objects.requireNonNull(requestId, "Adjustment request id is required");
		var previous = movements.findById(requestId);
		if (previous.isPresent()) {
			return MovementView.from(requireSameAdjustment(previous.get(), variantId,
					targetQuantity, reason));
		}
		UUID actorId = security.requireActorId();
		Stock stock = stockForUpdate(variantId);
		previous = movements.findById(requestId);
		if (previous.isPresent()) {
			return MovementView.from(requireSameAdjustment(previous.get(), variantId,
					targetQuantity, reason));
		}
		requireCurrent(stock, expectedUpdatedAt);
		long previousQuantity = stock.quantity();
		StockMovement movement = stock.adjust(requestId, targetQuantity, reason, actorId, clock.instant());
		Stock savedStock = stocks.save(stock);
		StockMovement savedMovement = movements.save(movement);
		events.stockChanged(savedStock, savedMovement);
		security.audit("STOCK_ADJUSTED", "STOCK", savedStock.id(), java.util.Map.of(
				"reason", reason.trim(),
				"previousQuantity", Long.toString(previousQuantity),
				"newQuantity", Long.toString(savedStock.quantity()),
				"productVariantId", savedStock.productVariantId().toString()));
		return MovementView.from(savedMovement);
	}

	/**
	 * Atualiza a quantidade mínima de estoque de uma variante, sem controle de concorrência
	 * otimista.
	 *
	 * @param variantId identificador da variante
	 * @param minimumStock nova quantidade mínima de estoque
	 * @return a visão do estoque atualizado
	 * @throws CatalogResourceNotFoundException se a variante/estoque não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_STOCK_ADJUST)
	public StockView updateMinimum(UUID variantId, long minimumStock) {
		return updateMinimum(variantId, minimumStock, null);
	}

	/**
	 * Atualiza a quantidade mínima de estoque de uma variante, registrando auditoria quando o
	 * valor muda. Executado em uma única transação.
	 *
	 * @param variantId identificador da variante
	 * @param minimumStock nova quantidade mínima de estoque
	 * @param expectedUpdatedAt momento esperado da última atualização do estoque, para
	 *        controle de concorrência otimista; pode ser {@code null} para ignorar a checagem
	 * @return a visão do estoque atualizado
	 * @throws com.spacefit.catalog.domain.CatalogConflictException se o estoque tiver sido
	 *         alterado desde que foi carregado
	 * @throws CatalogResourceNotFoundException se a variante/estoque não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_STOCK_ADJUST)
	public StockView updateMinimum(UUID variantId, long minimumStock, java.time.Instant expectedUpdatedAt) {
		Stock stock = stockForUpdate(variantId);
		requireCurrent(stock, expectedUpdatedAt);
		long previousMinimum = stock.minimumStock();
		stock.updateMinimumStock(minimumStock, clock.instant());
		Stock saved = stocks.save(stock);
		if (previousMinimum != saved.minimumStock()) {
			security.audit("STOCK_MINIMUM_CHANGED", "STOCK", saved.id(), java.util.Map.of(
					"previousMinimum", Long.toString(previousMinimum),
					"newMinimum", Long.toString(saved.minimumStock()),
					"productVariantId", saved.productVariantId().toString()));
		}
		return StockView.from(saved);
	}

	/**
	 * Consulta o estoque atual de uma variante.
	 *
	 * @param variantId identificador da variante
	 * @return a visão do estoque da variante
	 * @throws CatalogResourceNotFoundException se a variante/estoque não existir
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public StockView get(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return StockView.from(stocks.findByVariantId(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Stock for variant", variantId)));
	}

	/**
	 * Lista todos os estoques cuja quantidade disponível está abaixo do estoque mínimo
	 * configurado.
	 *
	 * @return a lista de visões de estoque com baixo nível de estoque
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public List<StockView> lowStock() {
		return stocks.findLowStock().stream().map(StockView::from).toList();
	}

	/**
	 * Lista o estoque de um conjunto de variantes.
	 *
	 * @param variantIds identificadores das variantes a consultar; não pode ser vazio/nulo
	 * @return lista de visões de estoque, uma por variante única solicitada
	 * @throws com.spacefit.catalog.domain.DomainValidationException se a coleção estiver vazia
	 *         ou for nula
	 * @throws CatalogResourceNotFoundException se alguma variante solicitada não possuir
	 *         estoque correspondente
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public List<StockView> list(Collection<UUID> variantIds) {
		if (variantIds == null || variantIds.isEmpty()) {
			throw new DomainValidationException("At least one variant id is required");
		}
		List<UUID> requested = variantIds.stream().distinct().toList();
		List<Stock> found = stocks.findByVariantIds(requested);
		if (found.size() != requested.size()) {
			java.util.Set<UUID> available = found.stream().map(Stock::productVariantId)
					.collect(java.util.stream.Collectors.toSet());
			UUID missing = requested.stream().filter(id -> !available.contains(id)).findFirst().orElseThrow();
			throw new CatalogResourceNotFoundException("Stock for variant", missing);
		}
		return found.stream().map(StockView::from).toList();
	}

	/**
	 * Pesquisa movimentos de estoque de acordo com os critérios e paginação informados.
	 *
	 * @param criteria critérios de busca de movimentos
	 * @param pageRequest parâmetros de paginação
	 * @return página de visões de movimento de estoque
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_MOVEMENT_READ)
	public PageResult<MovementView> movements(MovementSearchCriteria criteria, PageRequest pageRequest) {
		PageResult<StockMovement> result = movements.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(MovementView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}

	/** Busca o estoque da variante com bloqueio pessimista para atualização. */
	private Stock stockForUpdate(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return stocks.findByVariantIdForUpdate(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Stock for variant", variantId));
	}

	/** Monta uma referência de estoque opcional a partir do tipo e id, exigindo que ambos estejam presentes juntos. */
	private static StockReference optionalReference(String type, UUID id) {
		if (type == null && id == null) {
			return null;
		}
		if (type == null || id == null) {
			throw new DomainValidationException("Reference type and id must be provided together");
		}
		return new StockReference(type, id);
	}

    /** Garante que a referência informada não seja nula, exigida por certos tipos de movimento. */
    private static StockReference requireReference(StockReference reference) {
        if (reference == null) {
            throw new DomainValidationException("Movement reference is required");
        }
        return reference;
    }

	/** Verifica se o estoque não foi alterado desde o momento esperado, para concorrência otimista. */
	private static void requireCurrent(Stock stock, java.time.Instant expectedUpdatedAt) {
		if (expectedUpdatedAt != null && !stock.updatedAt().equals(expectedUpdatedAt)) {
			throw new CatalogConflictException("Stock changed since it was loaded; reload and review the operation");
		}
	}

	/** Valida que um movimento já existente com o mesmo requestId possui os mesmos dados da nova requisição. */
	private static StockMovement requireSameRequest(StockMovement movement, UUID variantId,
			StockMovementType type, long amount, StockReference reference, String reason) {
		if (!movement.productVariantId().equals(variantId) || movement.type() != type
				|| movement.quantity() != amount
				|| !Objects.equals(movement.referenceType(), reference == null ? null : reference.type())
				|| !Objects.equals(movement.referenceId(), reference == null ? null : reference.id())
				|| !Objects.equals(movement.reason(), normalizeReason(reason))) {
			throw new CatalogConflictException("Idempotency key was already used by another operation");
		}
		return movement;
	}

	/** Valida que um ajuste já existente com o mesmo requestId possui os mesmos dados da nova requisição. */
	private static StockMovement requireSameAdjustment(StockMovement movement, UUID variantId,
			long targetQuantity, String reason) {
		if (movement.type() != StockMovementType.ADJUSTMENT
				|| !movement.productVariantId().equals(variantId)
				|| movement.newQuantity() != targetQuantity
				|| !Objects.equals(movement.reason(), normalizeReason(reason))) {
			throw new CatalogConflictException("Idempotency key was already used by another operation");
		}
		return movement;
	}

	/** Normaliza o texto do motivo, retornando {@code null} quando vazio ou em branco. */
	private static String normalizeReason(String reason) {
		if (reason == null || reason.isBlank()) {
			return null;
		}
		return reason.strip();
	}
}
