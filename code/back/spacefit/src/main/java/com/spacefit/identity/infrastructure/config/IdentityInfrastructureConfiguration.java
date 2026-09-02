package com.spacefit.identity.infrastructure.config;

import com.spacefit.identity.application.port.UuidGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(IdentityInfrastructureProperties.class)
public class IdentityInfrastructureConfiguration {

	@Bean
	@ConditionalOnMissingBean(Clock.class)
	Clock identityClock() {
		return Clock.systemUTC();
	}

	@Bean
	UuidGenerator uuidGenerator() {
		return UUID::randomUUID;
	}

	@Bean
	Integer maximumAttempts(IdentityInfrastructureProperties properties) {
		return properties.getLogin().getMaximumAttempts();
	}

	@Bean
	Duration lockDuration(IdentityInfrastructureProperties properties) {
		return properties.getLogin().getLockDuration();
	}
}
