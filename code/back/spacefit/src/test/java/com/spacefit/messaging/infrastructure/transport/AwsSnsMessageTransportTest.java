package com.spacefit.messaging.infrastructure.transport;

import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessagingProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AwsSnsMessageTransportTest {

	@Test
	void publishesRawEnvelopeWithFilterAndCorrelationAttributes() {
		SnsClient sns = mock(SnsClient.class);
		MessagingProperties properties = new MessagingProperties();
		properties.getAws().setTopicArn("arn:aws:sns:sa-east-1:123456789012:dev-spacefit-business-events-v1");
		EventEnvelope envelope = new EventEnvelope(UUID.randomUUID(), "customer.registered", 1,
				Instant.parse("2026-09-02T15:00:00Z"), UUID.randomUUID(), UUID.randomUUID(),
				new ObjectMapper().createObjectNode().put("userId", UUID.randomUUID().toString()));

		new AwsSnsMessageTransport(sns, new ObjectMapper(), properties).send(envelope);

		ArgumentCaptor<PublishRequest> request = ArgumentCaptor.forClass(PublishRequest.class);
		verify(sns).publish(request.capture());
		assertEquals(properties.getAws().getTopicArn(), request.getValue().topicArn());
		assertEquals(envelope.eventType(), request.getValue().messageAttributes().get("eventType").stringValue());
		assertEquals("1", request.getValue().messageAttributes().get("version").stringValue());
		assertEquals(envelope.correlationId().toString(),
				request.getValue().messageAttributes().get("correlationId").stringValue());
	}
}
