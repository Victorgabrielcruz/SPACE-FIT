package com.spacefit.messaging;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties("spacefit.messaging")
public class MessagingProperties {

	public enum Transport { LOCAL, AWS }

	private Transport transport = Transport.LOCAL;
	private Duration retryDelay = Duration.ofSeconds(5);
	private int batchSize = 20;
	private final Aws aws = new Aws();

	public Transport getTransport() { return transport; }
	public void setTransport(Transport transport) { this.transport = transport; }
	public Duration getRetryDelay() { return retryDelay; }
	public void setRetryDelay(Duration retryDelay) { this.retryDelay = retryDelay; }
	public int getBatchSize() { return batchSize; }
	public void setBatchSize(int batchSize) { this.batchSize = batchSize; }
	public Aws getAws() { return aws; }

	public void validate() {
		if (retryDelay == null || retryDelay.isNegative() || retryDelay.isZero()) {
			throw new IllegalStateException("spacefit.messaging.retry-delay must be positive");
		}
		if (batchSize < 1 || batchSize > 100) {
			throw new IllegalStateException("spacefit.messaging.batch-size must be between 1 and 100");
		}
		if (transport == Transport.AWS) {
			if (blank(aws.region) || blank(aws.topicArn) || aws.queueUrls.isEmpty()
					|| aws.queueUrls.stream().anyMatch(MessagingProperties::blank)) {
				throw new IllegalStateException("AWS messaging requires region, topic-arn and queue-urls");
			}
		}
	}

	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}

	public static class Aws {
		private String region;
		private String topicArn;
		private List<String> queueUrls = new ArrayList<>();

		public String getRegion() { return region; }
		public void setRegion(String region) { this.region = region; }
		public String getTopicArn() { return topicArn; }
		public void setTopicArn(String topicArn) { this.topicArn = topicArn; }
		public List<String> getQueueUrls() { return List.copyOf(queueUrls); }
		public void setQueueUrls(List<String> queueUrls) {
			this.queueUrls = queueUrls == null ? new ArrayList<>() : new ArrayList<>(queueUrls);
		}
	}
}
