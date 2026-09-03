package com.spacefit.messaging.infrastructure.config;

import com.spacefit.messaging.MessagingProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "spacefit.messaging.transport", havingValue = "aws")
class AwsMessagingConfiguration {

	@Bean(destroyMethod = "close")
	SnsClient snsClient(MessagingProperties properties) {
		return SnsClient.builder().region(Region.of(properties.getAws().getRegion())).build();
	}

	@Bean(destroyMethod = "close")
	SqsClient sqsClient(MessagingProperties properties) {
		return SqsClient.builder().region(Region.of(properties.getAws().getRegion())).build();
	}
}
