package com.spacefit.identity.application.model;

import java.util.UUID;

public record OwnerBootstrapCommand(boolean enabled, String email, PasswordInput password, UUID correlationId) {
}
