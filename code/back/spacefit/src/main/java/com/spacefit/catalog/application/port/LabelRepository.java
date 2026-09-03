package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.label.Label;

import java.util.Optional;
import java.util.UUID;

public interface LabelRepository {

	Optional<Label> findById(UUID id);

	Optional<Label> findByProductVariantId(UUID productVariantId);

	Optional<Label> findByCode(String code);

	Optional<Label> findByBarcode(String barcode);

	Label save(Label label);
}
