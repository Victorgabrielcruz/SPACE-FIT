package com.spacefit.identity.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Arrays;

@ConfigurationProperties(prefix = "spacefit.identity")
public final class IdentityInfrastructureProperties {

	private final Login login = new Login();
	private final BootstrapOwner bootstrapOwner = new BootstrapOwner();

	public Login getLogin() {
		return login;
	}

	public BootstrapOwner getBootstrapOwner() {
		return bootstrapOwner;
	}

	public static final class Login {

		private int maximumAttempts = 5;
		private Duration lockDuration = Duration.ofMinutes(15);

		public int getMaximumAttempts() {
			return maximumAttempts;
		}

		public void setMaximumAttempts(int maximumAttempts) {
			if (maximumAttempts < 1) {
				throw new IllegalArgumentException("Maximum login attempts must be positive");
			}
			this.maximumAttempts = maximumAttempts;
		}

		public Duration getLockDuration() {
			return lockDuration;
		}

		public void setLockDuration(Duration lockDuration) {
			if (lockDuration == null || lockDuration.isZero() || lockDuration.isNegative()) {
				throw new IllegalArgumentException("Login lock duration must be positive");
			}
			this.lockDuration = lockDuration;
		}
	}

	public static final class BootstrapOwner {

		private boolean enabled;
		private String email;
		private char[] password = new char[0];

		public boolean isEnabled() {
			return enabled;
		}

		public void setEnabled(boolean enabled) {
			this.enabled = enabled;
		}

		public String getEmail() {
			return email;
		}

		public void setEmail(String email) {
			this.email = email;
		}

		public char[] passwordCopy() {
			return password.clone();
		}

		public void setPassword(char[] password) {
			clearPassword();
			this.password = password == null ? new char[0] : password.clone();
			if (password != null) {
				Arrays.fill(password, '\0');
			}
		}

		public void clearPassword() {
			Arrays.fill(password, '\0');
			password = new char[0];
		}

		@Override
		public String toString() {
			return "BootstrapOwner[enabled=" + enabled + ", email="
					+ (email == null || email.isBlank() ? "<unset>" : "[PROTECTED]")
					+ ", password=[PROTECTED]]";
		}
	}
}
