package com.spacefit.messaging.infrastructure.consumer;

import tools.jackson.databind.ObjectMapper;
import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessagingProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

@Component
@ConditionalOnProperty(name = "spacefit.messaging.transport", havingValue = "aws")
class AwsSqsMessagePoller {

	private static final Logger LOGGER = LoggerFactory.getLogger(AwsSqsMessagePoller.class);

	private final SqsClient sqs;
	private final ObjectMapper mapper;
	private final InboundMessageProcessor processor;
	private final MessagingProperties properties;

	AwsSqsMessagePoller(SqsClient sqs, ObjectMapper mapper, InboundMessageProcessor processor,
			MessagingProperties properties) {
		this.sqs = sqs;
		this.mapper = mapper;
		this.processor = processor;
		this.properties = properties;
	}

	@Scheduled(fixedDelayString = "${spacefit.messaging.aws.poll-interval:1s}")
	public void poll() {
		properties.getAws().getQueueUrls().forEach(this::pollQueue);
	}

	private void pollQueue(String queueUrl) {
		var response = sqs.receiveMessage(ReceiveMessageRequest.builder()
				.queueUrl(queueUrl).waitTimeSeconds(20).maxNumberOfMessages(10).build());
		for (Message message : response.messages()) {
			try {
				EventEnvelope envelope = mapper.readValue(message.body(), EventEnvelope.class);
				processor.process(envelope);
				sqs.deleteMessage(DeleteMessageRequest.builder()
						.queueUrl(queueUrl).receiptHandle(message.receiptHandle()).build());
			} catch (RuntimeException failure) {
				LOGGER.warn("SQS message processing failed without ACK: messageId={}, failure={}",
						message.messageId(), failure.getClass().getSimpleName());
			}
		}
	}
}
