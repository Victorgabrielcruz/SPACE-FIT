package com.spacefit.messaging.infrastructure.transport;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessagingProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.MessageAttributeValue;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import java.util.Map;

@Component
@ConditionalOnProperty(name = "spacefit.messaging.transport", havingValue = "aws")
class AwsSnsMessageTransport implements MessageTransport {

	private final SnsClient sns;
	private final ObjectMapper mapper;
	private final MessagingProperties properties;

	AwsSnsMessageTransport(SnsClient sns, ObjectMapper mapper, MessagingProperties properties) {
		this.sns = sns;
		this.mapper = mapper;
		this.properties = properties;
	}

	@Override
	public void send(EventEnvelope envelope) {
		try {
			sns.publish(PublishRequest.builder()
					.topicArn(properties.getAws().getTopicArn())
					.message(mapper.writeValueAsString(envelope))
					.messageAttributes(Map.of(
							"eventType", attribute(envelope.eventType()),
							"version", attribute(Integer.toString(envelope.version())),
							"correlationId", attribute(envelope.correlationId().toString())))
					.build());
		} catch (JacksonException exception) {
			throw new IllegalStateException("Event envelope cannot be serialized", exception);
		}
	}

	private static MessageAttributeValue attribute(String value) {
		return MessageAttributeValue.builder().dataType("String").stringValue(value).build();
	}
}
