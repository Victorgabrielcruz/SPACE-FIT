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

@Validated
@RestController
@RequestMapping("/api/v1/admin/stock")
public class AdminStockController {

	private final InventoryApplicationService inventory;
	private final InventoryQueryService queries;

	public AdminStockController(InventoryApplicationService inventory, InventoryQueryService queries) {
		this.inventory = inventory;
		this.queries = queries;
	}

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

	@GetMapping("/summary")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public AdminInventorySummaryResponse summary() {
		return AdminInventorySummaryResponse.from(queries.summary());
	}

	@GetMapping("/items/{variantId}")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public AdminInventoryItemResponse item(@PathVariable UUID variantId) {
		return AdminInventoryItemResponse.from(queries.get(variantId));
	}

	@GetMapping("/variants/{variantId}")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public AdminStockResponse get(@PathVariable UUID variantId) {
		return AdminStockResponse.from(inventory.get(variantId));
	}

	@GetMapping("/variants")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public List<AdminStockResponse> list(@RequestParam @Size(min = 1, max = 500) List<UUID> variantId) {
		return inventory.list(variantId).stream().map(AdminStockResponse::from).toList();
	}

	@GetMapping("/low")
	@PreAuthorize("hasAuthority('STOCK_READ')")
	public List<AdminStockResponse> low() {
		return inventory.lowStock().stream().map(AdminStockResponse::from).toList();
	}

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

	@PostMapping("/adjustments")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('STOCK_ADJUST')")
	public AdminMovementResponse adjust(@Valid @RequestBody StockAdjustmentRequest request) {
		return AdminMovementResponse.from(inventory.adjust(request.requestId(), request.expectedUpdatedAt(),
				request.productVariantId(), request.targetQuantity(),
				request.reason()));
	}

	@PatchMapping("/variants/{variantId}/minimum")
	@PreAuthorize("hasAuthority('STOCK_ADJUST')")
	public AdminStockResponse minimum(@PathVariable UUID variantId,
			@Valid @RequestBody UpdateMinimumStockRequest request) {
		return AdminStockResponse.from(inventory.updateMinimum(variantId, request.minimumStock(),
				request.expectedUpdatedAt()));
	}

}
