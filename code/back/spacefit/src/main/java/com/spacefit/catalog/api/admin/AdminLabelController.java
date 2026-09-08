package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.LabelApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin")
public class AdminLabelController {

	private final LabelApplicationService labels;

	public AdminLabelController(LabelApplicationService labels) {
		this.labels = labels;
	}

	@PostMapping("/variants/{variantId}/label")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('LABEL_MANAGE')")
	public AdminLabelResponse generate(@PathVariable UUID variantId) {
		return AdminLabelResponse.from(labels.generate(variantId));
	}

	@GetMapping("/variants/{variantId}/label")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminLabelResponse byVariant(@PathVariable UUID variantId) {
		return AdminLabelResponse.from(labels.getByVariant(variantId));
	}

	@GetMapping("/labels/{labelId}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminLabelResponse get(@PathVariable UUID labelId) {
		return AdminLabelResponse.from(labels.get(labelId));
	}

	@GetMapping("/labels/by-code/{code}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminLabelResponse byCode(@PathVariable String code) {
		return AdminLabelResponse.from(labels.findByCode(code));
	}

	@GetMapping("/labels/by-barcode/{barcode}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminLabelResponse byBarcode(@PathVariable String barcode) {
		return AdminLabelResponse.from(labels.findByBarcode(barcode));
	}

	@PatchMapping("/labels/{labelId}/status")
	@PreAuthorize("hasAuthority('LABEL_MANAGE')")
	public AdminLabelResponse status(@PathVariable UUID labelId,
			@Valid @RequestBody LabelStatusRequest request) {
		return AdminLabelResponse.from(labels.setActive(labelId, request.active()));
	}

	@GetMapping("/labels/{labelId}/print-data")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public LabelPrintDataResponse printData(@PathVariable UUID labelId) {
		return LabelPrintDataResponse.from(labels.printData(labelId));
	}

	@GetMapping("/labels/print-data")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public List<LabelPrintDataResponse> printData(
			@RequestParam @Size(min = 1, max = 100) List<UUID> labelId) {
		return labels.printData(labelId).stream().map(LabelPrintDataResponse::from).toList();
	}
}
