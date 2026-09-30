package com.spacefit.order.api;

import com.spacefit.order.*;
import com.spacefit.order.application.InvalidDeliveryAcceptanceException;
import com.spacefit.shared.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import java.math.BigDecimal;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(CheckoutAcceptanceEndpointSecurityTest.Config.class)
@WebAppConfiguration
class CheckoutAcceptanceEndpointSecurityTest {
    static final UUID CUSTOMER = UUID.randomUUID(), ACTOR = UUID.randomUUID(), CORRELATION = UUID.randomUUID();
    final MockMvc mvc;
    @Autowired CheckoutAcceptanceEndpointSecurityTest(WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    @Test void noticeRequiresPermissionAndIsNotCached() throws Exception {
        mvc.perform(get("/api/v1/checkout/delivery-policy").with(user("customer").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/checkout/delivery-policy").with(user("customer")
                .authorities(new SimpleGrantedAuthority("ORDER_CREATE"))))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.version").value(DeliveryPolicy.VERSION))
                .andExpect(jsonPath("$.provisional").value(true));
    }
    @Test void bodyCannotSupplyTrustedIdentityTimeOrContentAndCsrfIsRequired() throws Exception {
        String body = """
                {"requestId":"%s","cartVersion":1,"cartItemIds":["%s"],"fulfillmentType":"DELIVERY",
                 "addressId":"%s","deliveryAccepted":true,"deliveryPolicyVersion":"%s",
                 "customerId":"%s","actorId":"%s","acceptedAt":"2000-01-01T00:00:00Z","notice":"forged"}
                """.formatted(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), DeliveryPolicy.VERSION,
                UUID.randomUUID(), UUID.randomUUID());
        mvc.perform(post("/api/v1/checkout").with(user("customer").authorities(new SimpleGrantedAuthority("ORDER_CREATE")))
                .contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/checkout").with(csrf()).with(user("customer").authorities(new SimpleGrantedAuthority("ORDER_CREATE")))
                .contentType("application/json").content(body)).andExpect(status().isCreated());
    }
    @Test void acceptanceValidationMapsToSpecificBadRequest() throws Exception {
        mvc.perform(post("/api/v1/checkout").with(csrf()).with(user("customer").authorities(new SimpleGrantedAuthority("ORDER_CREATE")))
                .contentType("application/json").content("""
                {"requestId":"%s","cartVersion":1,"cartItemIds":["%s"],"fulfillmentType":"DELIVERY","addressId":"%s"}
                """.formatted(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID())))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("INVALID_DELIVERY_ACCEPTANCE"));
    }
    @Configuration(proxyBeanMethods=false)
    @EnableWebMvc @EnableWebSecurity @EnableMethodSecurity
    @Import({CheckoutController.class, OrderPaymentExceptionHandler.class})
    static class Config {
        @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
            http.authorizeHttpRequests(a -> a.anyRequest().authenticated()); return http.build();
        }
        @Bean OrderCheckoutApi checkout() {
            var api = mock(OrderCheckoutApi.class);
            when(api.checkout(any())).thenAnswer(i -> {
                CheckoutCommand command = i.getArgument(0);
                org.junit.jupiter.api.Assertions.assertEquals(CUSTOMER, command.customerId());
                org.junit.jupiter.api.Assertions.assertEquals(ACTOR, command.actorId());
                org.junit.jupiter.api.Assertions.assertEquals(CORRELATION, command.correlationId());
                if (!command.deliveryAccepted()) throw new InvalidDeliveryAcceptanceException();
                org.junit.jupiter.api.Assertions.assertEquals(DeliveryPolicy.VERSION, command.deliveryPolicyVersion());
                return new CheckoutOrderView(UUID.randomUUID(), "SF-1", CUSTOMER, UUID.randomUUID(), UUID.randomUUID(),
                        BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.TEN, FulfillmentType.DELIVERY, "PENDING_PAYMENT");
            }); return api;
        }
        @Bean CurrentCustomer customer() { return () -> Optional.of(CUSTOMER); }
        @Bean CurrentActor actor() { return () -> Optional.of(new CurrentActorView(ACTOR, Set.of("ORDER_CREATE"))); }
        @Bean CorrelationContext correlation() { return () -> CORRELATION; }
    }
}
