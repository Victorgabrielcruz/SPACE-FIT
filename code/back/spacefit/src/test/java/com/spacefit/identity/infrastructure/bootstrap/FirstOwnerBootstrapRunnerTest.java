package com.spacefit.identity.infrastructure.bootstrap;

import com.spacefit.identity.application.BootstrapFirstOwner;
import com.spacefit.identity.application.model.OwnerBootstrapCommand;
import com.spacefit.identity.application.model.OwnerBootstrapResult;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.infrastructure.config.IdentityInfrastructureProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FirstOwnerBootstrapRunnerTest {

	@Test
	void staysDisabledByDefaultAndClearsAnyConfiguredSecret() {
		BootstrapFirstOwner useCase = mock(BootstrapFirstOwner.class);
		IdentityInfrastructureProperties properties = new IdentityInfrastructureProperties();
		properties.getBootstrapOwner().setPassword("should not remain in memory".toCharArray());
		FirstOwnerBootstrapRunner runner = new FirstOwnerBootstrapRunner(useCase, UUID::randomUUID, properties);

		runner.run(new DefaultApplicationArguments());

		verifyNoInteractions(useCase);
		assertArrayEquals(new char[0], properties.getBootstrapOwner().passwordCopy());
	}

	@Test
	void invokesExplicitBootstrapAndErasesPasswordAfterUse() {
		BootstrapFirstOwner useCase = mock(BootstrapFirstOwner.class);
		IdentityInfrastructureProperties properties = new IdentityInfrastructureProperties();
		properties.getBootstrapOwner().setEnabled(true);
		properties.getBootstrapOwner().setEmail("owner@spacefit.com");
		properties.getBootstrapOwner().setPassword("correct horse battery staple".toCharArray());
		UUID correlationId = UUID.randomUUID();
		UuidGenerator uuids = () -> correlationId;
		when(useCase.bootstrap(org.mockito.ArgumentMatchers.any()))
				.thenReturn(new OwnerBootstrapResult(OwnerBootstrapResult.Status.CREATED, UUID.randomUUID()));
		FirstOwnerBootstrapRunner runner = new FirstOwnerBootstrapRunner(useCase, uuids, properties);

		runner.run(new DefaultApplicationArguments());

		ArgumentCaptor<OwnerBootstrapCommand> command = ArgumentCaptor.forClass(OwnerBootstrapCommand.class);
		verify(useCase).bootstrap(command.capture());
		assertFalse(command.getValue().password().toString().contains("correct horse"));
		assertArrayEquals(new char["correct horse battery staple".length()], command.getValue().password().copy());
		assertArrayEquals(new char[0], properties.getBootstrapOwner().passwordCopy());
	}
}
