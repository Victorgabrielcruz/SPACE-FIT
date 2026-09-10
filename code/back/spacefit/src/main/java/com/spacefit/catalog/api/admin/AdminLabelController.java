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

/**
 * Controller REST administrativo responsável pela geração e consulta de etiquetas (labels) de
 * variantes de produto, incluindo busca por código, código de barras e obtenção de dados
 * formatados para impressão, sob o path base {@code /api/v1/admin}. Destinado ao painel
 * administrativo autenticado do SpaceFit, com cada operação protegida por permissões específicas
 * verificadas via {@code @PreAuthorize}.
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin")
public class AdminLabelController {

	private final LabelApplicationService labels;

	/** @param labels serviço de aplicação de etiquetas */
	public AdminLabelController(LabelApplicationService labels) {
		this.labels = labels;
	}

	/**
	 * Gera uma nova etiqueta (label) para a variante de produto informada, atribuindo código e
	 * código de barras. Requer a permissão {@code LABEL_MANAGE}.
	 *
	 * @param variantId identificador da variante de produto, informado como variável de path
	 * @return etiqueta recém-gerada, como {@link AdminLabelResponse} (HTTP 201 Created)
	 * @throws jakarta.persistence.EntityNotFoundException se a variante não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 * @throws IllegalStateException se já existir uma etiqueta para a variante (conflito),
	 *         traduzido para HTTP 409 Conflict
	 */
	@PostMapping("/variants/{variantId}/label")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('LABEL_MANAGE')")
	public AdminLabelResponse generate(@PathVariable UUID variantId) {
		return AdminLabelResponse.from(labels.generate(variantId));
	}

	/**
	 * Busca a etiqueta associada a uma variante de produto específica.
	 * Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param variantId identificador da variante de produto, informado como variável de path
	 * @return etiqueta encontrada, como {@link AdminLabelResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se não existir etiqueta para a variante
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/variants/{variantId}/label")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminLabelResponse byVariant(@PathVariable UUID variantId) {
		return AdminLabelResponse.from(labels.getByVariant(variantId));
	}

	/**
	 * Recupera uma etiqueta pelo seu identificador. Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param labelId identificador da etiqueta, informado como variável de path
	 * @return etiqueta encontrada, como {@link AdminLabelResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a etiqueta não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/labels/{labelId}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminLabelResponse get(@PathVariable UUID labelId) {
		return AdminLabelResponse.from(labels.get(labelId));
	}

	/**
	 * Recupera uma etiqueta pelo seu código único. Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param code código da etiqueta, informado como variável de path
	 * @return etiqueta encontrada, como {@link AdminLabelResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se nenhuma etiqueta com o código
	 *         informado for encontrada (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/labels/by-code/{code}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminLabelResponse byCode(@PathVariable String code) {
		return AdminLabelResponse.from(labels.findByCode(code));
	}

	/**
	 * Recupera uma etiqueta pelo seu código de barras. Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param barcode código de barras da etiqueta, informado como variável de path
	 * @return etiqueta encontrada, como {@link AdminLabelResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se nenhuma etiqueta com o código de
	 *         barras informado for encontrada (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/labels/by-barcode/{barcode}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminLabelResponse byBarcode(@PathVariable String barcode) {
		return AdminLabelResponse.from(labels.findByBarcode(barcode));
	}

	/**
	 * Ativa ou desativa uma etiqueta. Requer a permissão {@code LABEL_MANAGE}.
	 *
	 * @param labelId identificador da etiqueta, informado como variável de path
	 * @param request corpo da requisição contendo o novo status de ativação desejado
	 * @return etiqueta com o status atualizado, como {@link AdminLabelResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a etiqueta não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PatchMapping("/labels/{labelId}/status")
	@PreAuthorize("hasAuthority('LABEL_MANAGE')")
	public AdminLabelResponse status(@PathVariable UUID labelId,
			@Valid @RequestBody LabelStatusRequest request) {
		return AdminLabelResponse.from(labels.setActive(labelId, request.active()));
	}

	/**
	 * Obtém os dados formatados de uma etiqueta específica para geração de impressão física.
	 * Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param labelId identificador da etiqueta, informado como variável de path
	 * @return dados de impressão da etiqueta, como {@link LabelPrintDataResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a etiqueta não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/labels/{labelId}/print-data")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public LabelPrintDataResponse printData(@PathVariable UUID labelId) {
		return LabelPrintDataResponse.from(labels.printData(labelId));
	}

	/**
	 * Obtém os dados formatados de várias etiquetas de uma só vez, para geração de impressão em lote.
	 * Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param labelId lista de identificadores das etiquetas, informada como parâmetro de
	 *                requisição, contendo de 1 a 100 elementos
	 * @return lista de dados de impressão das etiquetas encontradas, como
	 *         {@link LabelPrintDataResponse} (HTTP 200 OK)
	 */
	@GetMapping("/labels/print-data")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public List<LabelPrintDataResponse> printData(
			@RequestParam @Size(min = 1, max = 100) List<UUID> labelId) {
		return labels.printData(labelId).stream().map(LabelPrintDataResponse::from).toList();
	}
}
