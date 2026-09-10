package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.api.common.PageResponse;
import com.spacefit.catalog.application.InventoryApplicationService;
import com.spacefit.catalog.application.InventoryQueryService;
import com.spacefit.catalog.application.model.InventorySearchCriteria;
import com.spacefit.catalog.application.model.InventorySort;
import com.spacefit.catalog.application.model.InventoryStatus;
import com.spacefit.catalog.application.model.MovementSearchCriteria;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.domain.stock.StockMovementType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Controller REST administrativo responsável pela gestão de estoque do catálogo (consulta de
 * itens de inventário, resumo, listagem, itens com estoque baixo, histórico de movimentações,
 * registro de entradas/saídas, ajustes de quantidade e atualização de estoque mínimo), sob o
 * path base {@code /api/v1/admin/stock}. Destinado ao painel administrativo autenticado do
 * SpaceFit, com cada operação protegida por permissões específicas verificadas via
 * {@code @PreAuthorize}.
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/stock")
public class AdminStockController {

	private final InventoryApplicationService inventory;
	private final InventoryQueryService queries;

	/**
	 * @param inventory serviço de comandos de estoque
	 * @param queries serviço de consultas de inventário
	 */
	public AdminStockController(InventoryApplicationService inventory, InventoryQueryService queries) {
		this.inventory = inventory;
		this.queries = queries;
	}

	/**
	 * Busca itens de inventário de forma paginada, aplicando filtros opcionais de texto, categoria
	 * e status de estoque, com ordenação configurável. Requer a permissão {@code STOCK_READ}.
	 *
	 * @param query termo de busca textual opcional, limitado a 200 caracteres, enviado como
	 *              parâmetro de requisição
	 * @param categoryId identificador opcional da categoria para filtrar os itens
	 * @param status filtro de status do estoque (padrão {@code ALL})
	 * @param sort critério de ordenação dos resultados (padrão {@code NAME_ASC})
	 * @param page número da página desejada, começando em zero (padrão {@code 0})
	 * @param size quantidade de itens por página, entre 1 e 100 (padrão {@code 20})
	 * @return página de itens de inventário convertidos em {@link AdminInventoryItemResponse},
	 *         envolvida em {@link PageResponse} (HTTP 200 OK)
	 */
	@GetMapping
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public PageResponse<AdminInventoryItemResponse> search(
			@RequestParam(required = false) @Size(max = 200) String query,
			@RequestParam(required = false) UUID categoryId,
			@RequestParam(defaultValue = "ALL") InventoryStatus status,
			@RequestParam(defaultValue = "NAME_ASC") InventorySort sort,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return PageResponse.from(queries.search(new InventorySearchCriteria(query, categoryId, status, sort),
				new PageRequest(page, size)), AdminInventoryItemResponse::from);
	}

	/**
	 * Retorna um resumo estatístico do inventário (por exemplo, totais de itens em estoque, itens
	 * com estoque baixo e itens esgotados). Requer a permissão {@code STOCK_READ}.
	 *
	 * @return resumo do inventário, como {@link AdminInventorySummaryResponse} (HTTP 200 OK)
	 */
	@GetMapping("/summary")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public AdminInventorySummaryResponse summary() {
		return AdminInventorySummaryResponse.from(queries.summary());
	}

	/**
	 * Recupera o item de inventário (visão de leitura enriquecida) associado a uma variante de
	 * produto específica. Requer a permissão {@code STOCK_READ}.
	 *
	 * @param variantId identificador da variante de produto, informado como variável de path
	 * @return item de inventário encontrado, como {@link AdminInventoryItemResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a variante não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/items/{variantId}")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public AdminInventoryItemResponse item(@PathVariable UUID variantId) {
		return AdminInventoryItemResponse.from(queries.get(variantId));
	}

	/**
	 * Recupera o registro de estoque bruto de uma variante de produto específica.
	 * Requer a permissão {@code STOCK_READ}.
	 *
	 * @param variantId identificador da variante de produto, informado como variável de path
	 * @return registro de estoque encontrado, como {@link AdminStockResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a variante não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/variants/{variantId}")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public AdminStockResponse get(@PathVariable UUID variantId) {
		return AdminStockResponse.from(inventory.get(variantId));
	}

	/**
	 * Lista os registros de estoque de múltiplas variantes de produto de uma só vez.
	 * Requer a permissão {@code STOCK_READ}.
	 *
	 * @param variantId lista de identificadores das variantes, informada como parâmetro de
	 *                  requisição, contendo de 1 a 500 elementos
	 * @return lista de registros de estoque encontrados, como {@link AdminStockResponse}
	 *         (HTTP 200 OK)
	 */
	@GetMapping("/variants")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public List<AdminStockResponse> list(@RequestParam @Size(min = 1, max = 500) List<UUID> variantId) {
		return inventory.list(variantId).stream().map(AdminStockResponse::from).toList();
	}

	/**
	 * Lista todos os registros de estoque que estão abaixo do nível mínimo configurado.
	 * Requer a permissão {@code STOCK_READ}.
	 *
	 * @return lista de registros de estoque com quantidade baixa, como {@link AdminStockResponse}
	 *         (HTTP 200 OK)
	 */
	@GetMapping("/low")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public List<AdminStockResponse> low() {
		return inventory.lowStock().stream().map(AdminStockResponse::from).toList();
	}

	/**
	 * Busca o histórico de movimentações de estoque de forma paginada, aplicando filtros opcionais
	 * de variante, tipo de movimentação, referência de origem e intervalo de datas.
	 * Requer a permissão {@code STOCK_MOVEMENT_READ}.
	 *
	 * @param variantId identificador opcional da variante de produto para filtrar as movimentações
	 * @param type tipo opcional da movimentação de estoque (entrada, saída, devolução, etc.)
	 * @param referenceType tipo opcional da referência de origem da movimentação (por exemplo,
	 *                      pedido ou ajuste manual)
	 * @param referenceId identificador opcional da referência de origem da movimentação
	 * @param from instante inicial opcional (inclusivo, em formato ISO-8601) do intervalo de busca
	 * @param to instante final opcional (inclusivo, em formato ISO-8601) do intervalo de busca
	 * @param page número da página desejada, começando em zero (padrão {@code 0})
	 * @param size quantidade de itens por página, entre 1 e 100 (padrão {@code 20})
	 * @return página de movimentações convertidas em {@link AdminMovementResponse}, envolvida em
	 *         {@link PageResponse} (HTTP 200 OK)
	 */
	@GetMapping("/movements")
	@PreAuthorize("hasAuthority('STOCK_MOVEMENT_READ')")
	public PageResponse<AdminMovementResponse> movements(
			@RequestParam(required = false) UUID variantId,
			@RequestParam(required = false) StockMovementType type,
			@RequestParam(required = false) String referenceType,
			@RequestParam(required = false) UUID referenceId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		var result = inventory.movements(new MovementSearchCriteria(variantId, type, referenceType,
				referenceId, from, to), new PageRequest(page, size));
		return PageResponse.from(result, AdminMovementResponse::from);
	}

	/**
	 * Registra uma movimentação de estoque (entrada, devolução, avaria ou saída manual) para uma
	 * variante de produto, aplicando o controle de concorrência otimista via
	 * {@code expectedUpdatedAt}. Requer a permissão {@code STOCK_ENTRY} quando o tipo da
	 * movimentação for {@code ENTRY} ou {@code RETURN}, ou {@code STOCK_EXIT} quando for
	 * {@code DAMAGE} ou {@code MANUAL_EXIT}.
	 *
	 * @param request corpo da requisição contendo o identificador da requisição (idempotência),
	 *                a data de atualização esperada, a variante, o tipo de movimentação, a
	 *                quantidade, a referência de origem e o motivo
	 * @return movimentação registrada, como {@link AdminMovementResponse} (HTTP 201 Created)
	 * @throws jakarta.persistence.EntityNotFoundException se a variante não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 * @throws IllegalStateException se houver conflito de concorrência (versão desatualizada) ou
	 *         a movimentação resultar em estoque inválido, traduzido para HTTP 409 Conflict
	 */
	@PostMapping("/movements")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("((#request.type == T(com.spacefit.catalog.domain.stock.StockMovementType).ENTRY || "
			+ "#request.type == T(com.spacefit.catalog.domain.stock.StockMovementType).RETURN) && "
			+ "hasAuthority('STOCK_ENTRY')) || ((#request.type == "
			+ "T(com.spacefit.catalog.domain.stock.StockMovementType).DAMAGE || #request.type == "
			+ "T(com.spacefit.catalog.domain.stock.StockMovementType).MANUAL_EXIT) && hasAuthority('STOCK_EXIT'))")
	public AdminMovementResponse record(@Valid @RequestBody StockMovementRequest request) {
		return AdminMovementResponse.from(inventory.record(request.requestId(), request.expectedUpdatedAt(),
				request.productVariantId(), request.type(),
				request.quantity(), request.referenceType(), request.referenceId(), request.reason()));
	}

	/**
	 * Ajusta o estoque de uma variante de produto para uma quantidade-alvo absoluta, registrando a
	 * movimentação correspondente com controle de concorrência otimista via
	 * {@code expectedUpdatedAt}. Requer a permissão {@code STOCK_ADJUST}.
	 *
	 * @param request corpo da requisição contendo o identificador da requisição (idempotência),
	 *                a data de atualização esperada, a variante, a quantidade-alvo desejada e o
	 *                motivo do ajuste
	 * @return movimentação de ajuste registrada, como {@link AdminMovementResponse}
	 *         (HTTP 201 Created)
	 * @throws jakarta.persistence.EntityNotFoundException se a variante não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 * @throws IllegalStateException se houver conflito de concorrência (versão desatualizada),
	 *         traduzido para HTTP 409 Conflict
	 */
	@PostMapping("/adjustments")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('STOCK_ADJUST')")
	public AdminMovementResponse adjust(@Valid @RequestBody StockAdjustmentRequest request) {
		return AdminMovementResponse.from(inventory.adjust(request.requestId(), request.expectedUpdatedAt(),
				request.productVariantId(), request.targetQuantity(),
				request.reason()));
	}

	/**
	 * Atualiza o nível mínimo de estoque configurado para uma variante de produto, utilizado para
	 * o alerta de estoque baixo, com controle de concorrência otimista via
	 * {@code expectedUpdatedAt}. Requer a permissão {@code STOCK_ADJUST}.
	 *
	 * @param variantId identificador da variante de produto, informado como variável de path
	 * @param request corpo da requisição contendo o novo estoque mínimo e a data de atualização
	 *                esperada
	 * @return registro de estoque atualizado, como {@link AdminStockResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a variante não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 * @throws IllegalStateException se houver conflito de concorrência (versão desatualizada),
	 *         traduzido para HTTP 409 Conflict
	 */
	@PatchMapping("/variants/{variantId}/minimum")
	@PreAuthorize("hasAuthority('STOCK_ADJUST')")
	public AdminStockResponse minimum(@PathVariable UUID variantId,
			@Valid @RequestBody UpdateMinimumStockRequest request) {
		return AdminStockResponse.from(inventory.updateMinimum(variantId, request.minimumStock(),
				request.expectedUpdatedAt()));
	}

}
