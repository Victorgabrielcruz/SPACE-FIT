package com.spacefit.messaging;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MessagingPropertiesTest {

	@Test
	void localTransportRequiresNoAwsCredentials() {
		assertDoesNotThrow(new MessagingProperties()::validate);
	}

	@Test
	void awsTransportFailsFastWithoutCompleteTopology() {
		MessagingProperties properties = new MessagingProperties();
		properties.setTransport(MessagingProperties.Transport.AWS);
		assertThrows(IllegalStateException.class, properties::validate);

		properties.getAws().setRegion("sa-east-1");
		properties.getAws().setTopicArn("arn:aws:sns:sa-east-1:123456789012:dev-spacefit-business-events-v1");
		properties.getAws().setQueueUrls(List.of("https://sqs.sa-east-1.amazonaws.com/123/identity"));
		assertDoesNotThrow(properties::validate);
	}
}
