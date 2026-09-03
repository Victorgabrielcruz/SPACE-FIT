package com.spacefit.catalog.domain.label;

import com.spacefit.catalog.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LabelTest {

	@Test
	void generatesStableCodeAndUsesItAsDefaultBarcode() {
		LabelCode code = LabelCode.fromSequence(1234);
		Label label = Label.create(UUID.randomUUID(), UUID.randomUUID(), code, Instant.EPOCH);

		assertEquals("SF-00001234", code.value());
		assertEquals(code.value(), label.barcode());
		assertTrue(label.active());
	}

	@Test
	void validatesSequenceAndReactivatesSameLabel() {
		assertThrows(DomainValidationException.class, () -> LabelCode.fromSequence(0));
		assertThrows(DomainValidationException.class, () -> new LabelCode("OTHER-1"));

		Label label = Label.create(UUID.randomUUID(), UUID.randomUUID(),
				LabelCode.fromSequence(1), Instant.EPOCH);
		label.deactivate();
		assertFalse(label.active());
		label.activate();
		assertTrue(label.active());
	}
}
