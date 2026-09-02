package com.spacefit;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ArchitectureVerificationTest {

	@Test
	void verifiesModuleBoundariesAndCycles() {
		ApplicationModules.of(SpacefitApplication.class).verify();
	}
}
