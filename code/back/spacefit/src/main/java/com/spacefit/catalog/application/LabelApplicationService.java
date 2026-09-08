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

public class LabelApplicationService {

	private final LabelRepository labels;
	private final ProductRepository products;
	private final LabelSequence sequence;
	private final CatalogIdGenerator ids;
	private final Clock clock;

	public LabelApplicationService(LabelRepository labels, ProductRepository products,
			LabelSequence sequence, CatalogIdGenerator ids, Clock clock) {
		this.labels = labels;
		this.products = products;
		this.sequence = sequence;
		this.ids = ids;
		this.clock = clock;
	}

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

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public LabelView get(UUID labelId) {
		return LabelView.from(label(labelId));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public LabelView getByVariant(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return LabelView.from(labels.findByProductVariantId(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Label for variant", variantId)));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public LabelView findByCode(String code) {
		String normalized = new LabelCode(code).value();
		return LabelView.from(labels.findByCode(normalized)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Label", normalized)));
	}

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public LabelView findByBarcode(String barcode) {
		String normalized = Label.normalizeBarcode(barcode);
		return LabelView.from(labels.findByBarcode(normalized)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Label", normalized)));
	}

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

	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public List<LabelPrintData> printData(List<UUID> labelIds) {
		Objects.requireNonNull(labelIds, "Label ids are required");
		return labelIds.stream().distinct().map(this::printData).toList();
	}

	private Label label(UUID id) {
		Objects.requireNonNull(id, "Label id is required");
		return labels.findById(id)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Label", id));
	}

	private Product productByVariant(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return products.findByVariantId(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", variantId));
	}

	private Product productByVariantForUpdate(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return products.findByVariantIdForUpdate(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", variantId));
	}
}
