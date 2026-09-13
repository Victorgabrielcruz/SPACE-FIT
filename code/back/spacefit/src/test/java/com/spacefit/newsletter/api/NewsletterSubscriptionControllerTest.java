package com.spacefit.newsletter.api;

import com.spacefit.newsletter.application.NewsletterSubscriptionService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class NewsletterSubscriptionControllerTest {
    private final NewsletterSubscriptionService service = mock(NewsletterSubscriptionService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new NewsletterSubscriptionController(service)).build();

    @Test
    void acceptsConsentedEmailWithoutExposingSubscriberData() throws Exception {
        mvc.perform(post("/api/v1/newsletter/subscriptions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"  musa@example.com  \",\"consent\":true}"))
                .andExpect(status().isNoContent()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string(""));
        verify(service).subscribe("musa@example.com");
    }

    @Test
    void rejectsInvalidEmailAndMissingOrRefusedConsent() throws Exception {
        for (String body : new String[]{
                "{\"email\":\"invalid\",\"consent\":true}",
                "{\"email\":\"musa@example.com\",\"consent\":false}",
                "{\"email\":\"musa@example.com\"}",
                "{\"email\":\"\",\"consent\":true}"}) {
            mvc.perform(post("/api/v1/newsletter/subscriptions").contentType(MediaType.APPLICATION_JSON)
                    .content(body)).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }
}
