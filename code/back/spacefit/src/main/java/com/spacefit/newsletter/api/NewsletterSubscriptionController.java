package com.spacefit.newsletter.api;

import com.spacefit.newsletter.application.NewsletterSubscriptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/newsletter/subscriptions")
public class NewsletterSubscriptionController {
    private final NewsletterSubscriptionService subscriptions;

    public NewsletterSubscriptionController(NewsletterSubscriptionService subscriptions) {
        this.subscriptions = subscriptions;
    }

    @PostMapping
    public ResponseEntity<Void> subscribe(@Valid @RequestBody SubscribeRequest request) {
        subscriptions.subscribe(request.email());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    public record SubscribeRequest(@NotBlank @Email @Size(max = 254) String email,
            @AssertTrue boolean consent) {
        public SubscribeRequest {
            email = email == null ? null : email.strip();
        }
    }
}
