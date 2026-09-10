package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.LabelPrintData;
import com.spacefit.catalog.application.model.LabelView;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.LabelRepository;
import com.spacefit.catalog.application.port.LabelSequence;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.domain.label.Label;
import com.spacefit.catalog.domain.label.LabelCode;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductVariant;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import java.util.List;

/**
 * Serviço de aplicação responsável pela geração e consulta de labels/etiquetas de variantes do
 * módulo {@code catalog}. Coordena os ports {@link LabelRepository} (persistência de labels),
 * {@link ProductRepository} (validação de produto/variante), {@link LabelSequence} (geração de
 * código sequencial único) e {@link CatalogIdGenerator}. Cada operação de mutação é executada
 * em uma única transação, garantindo atomicidade entre a geração/atualização da label e sua
 * persistência.
 */
public class LabelApplicationService {

	private final LabelRepository labels;
	private final ProductRepository products;
	private final LabelSequence sequence;
	private final CatalogIdGenerator ids;
	private final Clock clock;

	/**
	 * @param labels repositório de etiquetas
	 * @param products repositório de produtos e variantes
	 * @param sequence gerador sequencial de códigos de etiqueta
	 * @param ids gerador de identificadores do catálogo
	 * @param clock relógio usado na criação das etiquetas
	 */
	public LabelApplicationService(LabelRepository labels, ProductRepository products,
			LabelSequence sequence, CatalogIdGenerator ids, Clock clock) {
		this.labels = labels;
		this.products = products;
		this.sequence = sequence;
		this.ids = ids;
		this.clock = clock;
	}

	/**
	 * Gera (ou reativa, se já existir) a label de uma variante, atribuindo-lhe um código
	 * sequencial único quando criada pela primeira vez. Executado em uma única transação,
	 * garantindo que a geração do código e a persistência da label sejam atômicas.
	 *
	 * @param variantId identificador da variante
	 * @return a visão da label gerada ou reativada
	 * @throws CatalogResourceNotFoundException se a variante não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_LABEL_MANAGE)
	public LabelView generate(UUID variantId) {
		productByVariantForUpdate(variantId);
		var existing = labels.findByProductVariantId(variantId);
		if (existing.isPresent()) {
			existing.get().activate();
			return LabelView.from(labels.save(existing.get()));
		}
		Label label = Label.create(ids.generate(), variantId,
				LabelCode.fromSequence(sequence.nextValue()), clock.instant());
		return LabelView.from(labels.save(label));
	}

	/**
	 * Ativa ou desativa uma label existente.
	 *
	 * @param labelId identificador da label
	 * @param active {@code true} para ativar, {@code false} para desativar
	 * @return a visão da label após a mudança de status
	 * @throws CatalogResourceNotFoundException se a label não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_LABEL_MANAGE)
	public LabelView setActive(UUID labelId, boolean active) {
		Label label = label(labelId);
		if (active) {
			label.activate();
		} else {
			label.deactivate();
		}
		return LabelView.from(labels.save(label));
	}

	/**
	 * Consulta uma label pelo identificador.
	 *
	 * @param labelId identificador da label
	 * @return a visão da label encontrada
	 * @throws CatalogResourceNotFoundException se a label não existir
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public LabelView get(UUID labelId) {
		return LabelView.from(label(labelId));
	}

	/**
	 * Consulta a label associada a uma variante.
	 *
	 * @param variantId identificador da variante
	 * @return a visão da label da variante
	 * @throws CatalogResourceNotFoundException se a variante não possuir label
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public LabelView getByVariant(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return LabelView.from(labels.findByProductVariantId(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Label for variant", variantId)));
	}

	/**
	 * Localiza uma label pelo seu código sequencial.
	 *
	 * @param code código da label
	 * @return a visão da label encontrada
	 * @throws com.spacefit.catalog.domain.DomainValidationException se o código informado for
	 *         inválido
	 * @throws CatalogResourceNotFoundException se nenhuma label corresponder ao código
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public LabelView findByCode(String code) {
		String normalized = new LabelCode(code).value();
		return LabelView.from(labels.findByCode(normalized)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Label", normalized)));
	}

	/**
	 * Localiza uma label pelo seu código de barras.
	 *
	 * @param barcode código de barras da label
	 * @return a visão da label encontrada
	 * @throws CatalogResourceNotFoundException se nenhuma label corresponder ao código de barras
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public LabelView findByBarcode(String barcode) {
		String normalized = Label.normalizeBarcode(barcode);
		return LabelView.from(labels.findByBarcode(normalized)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Label", normalized)));
	}

	/**
	 * Monta os dados necessários para impressão física de uma label, incluindo dados do
	 * produto, categoria e variante.
	 *
	 * @param labelId identificador da label
	 * @return os dados de impressão da label
	 * @throws CatalogResourceNotFoundException se a label ou o produto/variante associados não
	 *         existirem
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public LabelPrintData printData(UUID labelId) {
		Label label = label(labelId);
		Product product = productByVariant(label.productVariantId());
		ProductVariant variant = product.variant(label.productVariantId());
		return new LabelPrintData(label.id(), label.code().value(), label.barcode(), product.id(),
				product.name(), product.categoryId(), product.category().name(), variant.id(), variant.sku(),
				variant.color(), variant.size(), variant.barcode(), product.effectivePrice(variant.id()));
	}

	/**
	 * Monta os dados de impressão para um lote de labels, ignorando identificadores duplicados.
	 *
	 * @param labelIds lista de identificadores de label a imprimir
	 * @return lista dos dados de impressão de cada label, na ordem informada
	 * @throws CatalogResourceNotFoundException se alguma label ou seu produto/variante
	 *         associados não existirem
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public List<LabelPrintData> printData(List<UUID> labelIds) {
		Objects.requireNonNull(labelIds, "Label ids are required");
		return labelIds.stream().distinct().map(this::printData).toList();
	}

	/** Busca a label pelo id, lançando exceção se não existir. */
	private Label label(UUID id) {
		Objects.requireNonNull(id, "Label id is required");
		return labels.findById(id)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Label", id));
	}

	/** Busca o produto dono da variante, lançando exceção se a variante não existir. */
	private Product productByVariant(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return products.findByVariantId(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", variantId));
	}

	/** Busca, com bloqueio pessimista para atualização, o produto dono da variante. */
	private Product productByVariantForUpdate(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return products.findByVariantIdForUpdate(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", variantId));
	}
}
