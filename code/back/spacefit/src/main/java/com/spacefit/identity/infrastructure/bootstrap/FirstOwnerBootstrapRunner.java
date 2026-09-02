package com.spacefit.identity.infrastructure.bootstrap;

import com.spacefit.identity.application.BootstrapFirstOwner;
import com.spacefit.identity.application.model.OwnerBootstrapCommand;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.infrastructure.config.IdentityInfrastructureProperties;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
final class FirstOwnerBootstrapRunner implements ApplicationRunner {

	private final BootstrapFirstOwner bootstrapFirstOwner;
	private final UuidGenerator uuidGenerator;
	private final IdentityInfrastructureProperties properties;

	FirstOwnerBootstrapRunner(BootstrapFirstOwner bootstrapFirstOwner, UuidGenerator uuidGenerator,
			IdentityInfrastructureProperties properties) {
		this.bootstrapFirstOwner = bootstrapFirstOwner;
		this.uuidGenerator = uuidGenerator;
		this.properties = properties;
	}

	@Override
	public void run(ApplicationArguments args) {
		IdentityInfrastructureProperties.BootstrapOwner bootstrap = properties.getBootstrapOwner();
		if (!bootstrap.isEnabled()) {
			bootstrap.clearPassword();
			return;
		}

		char[] rawPassword = bootstrap.passwordCopy();
		try {
			try (PasswordInput password = new PasswordInput(rawPassword)) {
				bootstrapFirstOwner.bootstrap(new OwnerBootstrapCommand(true, bootstrap.getEmail(), password,
						uuidGenerator.generate()));
			}
		} finally {
			Arrays.fill(rawPassword, '\0');
			bootstrap.clearPassword();
		}
	}
}
