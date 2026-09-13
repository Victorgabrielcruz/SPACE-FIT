package com.spacefit.newsletter.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Locale;

@Service
public class NewsletterSubscriptionService {
    private final NewsletterSubscriptions subscriptions;
    private final Clock clock;

    public NewsletterSubscriptionService(NewsletterSubscriptions subscriptions, Clock clock) {
        this.subscriptions = subscriptions;
        this.clock = clock;
    }

    @Transactional
    public void subscribe(String email) {
        subscriptions.subscribe(email.strip().toLowerCase(Locale.ROOT), clock.instant());
    }
}
