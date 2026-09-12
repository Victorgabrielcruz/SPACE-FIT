package com.spacefit.newsletter.application;

import java.time.Instant;

/** Porta de persistência para cadastros únicos, sem revelar se o e-mail já existe. */
public interface NewsletterSubscriptions {
    void subscribe(String email, Instant consentedAt);
}
