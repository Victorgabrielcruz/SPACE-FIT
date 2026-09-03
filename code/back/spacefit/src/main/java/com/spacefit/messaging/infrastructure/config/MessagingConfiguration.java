package com.spacefit.messaging.infrastructure.config;

import com.spacefit.messaging.MessagingProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(MessagingProperties.class)
class MessagingConfiguration {

	private final MessagingProperties properties;

	MessagingConfiguration(MessagingProperties properties) {
		this.properties = properties;
	}

	@PostConstruct
	void validate() {
		properties.validate();
	}
}
