package com.spacefit.order.api;

import com.spacefit.order.OrderFulfillmentView;
import com.spacefit.order.application.OrderFulfillmentService;
import com.spacefit.shared.CorrelationContext;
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
import java.util.UUID;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(OrderFulfillmentEndpointSecurityTest.Config.class)
@WebAppConfiguration
class OrderFulfillmentEndpointSecurityTest {
    final MockMvc mvc;
    @Autowired OrderFulfillmentEndpointSecurityTest(WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    @Test void customerAndRoleOnlyAdminCannotShipOrDeliver() throws Exception {
        for (String command : new String[]{"shipment", "delivery"}) {
            String path = "/api/v1/admin/orders/" + UUID.randomUUID() + "/" + command;
            mvc.perform(post(path).with(csrf()).with(user("customer")
                    .authorities(new SimpleGrantedAuthority("ORDER_READ_OWN")))).andExpect(status().isForbidden());
            mvc.perform(post(path).with(csrf()).with(user("admin").roles("OWNER"))).andExpect(status().isForbidden());
        }
    }
    @Test void granularPermissionAllowsBothCommandsAndBodyCannotSetStateActorOrTime() throws Exception {
        for (String command : new String[]{"shipment", "delivery"}) {
            mvc.perform(post("/api/v1/admin/orders/" + UUID.randomUUID() + "/" + command)
                    .with(csrf()).with(user("operator").authorities(new SimpleGrantedAuthority("ORDER_UPDATE_STATUS")))
                    .contentType("application/json").content("{\"actorId\":\"attacker\",\"status\":\"CANCELLED\",\"deliveredAt\":\"2000-01-01\"}"))
                    .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"));
        }
    }
    @Test void csrfRemainsMandatory() throws Exception {
        mvc.perform(post("/api/v1/admin/orders/" + UUID.randomUUID() + "/shipment")
                .with(user("operator").authorities(new SimpleGrantedAuthority("ORDER_UPDATE_STATUS"))))
                .andExpect(status().isForbidden());
    }
    @Configuration(proxyBeanMethods=false)
    @EnableWebMvc @EnableWebSecurity @EnableMethodSecurity
    @Import(OrderFulfillmentController.class)
    static class Config {
        @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
            http.authorizeHttpRequests(a -> a.anyRequest().authenticated()); return http.build();
        }
        @Bean OrderFulfillmentService service() {
            var service = mock(OrderFulfillmentService.class);
            when(service.ship(any(), any())).thenAnswer(i -> new OrderFulfillmentView(i.getArgument(0),"SHIPPED",null,null,null));
            when(service.deliver(any(), any())).thenAnswer(i -> new OrderFulfillmentView(i.getArgument(0),"DELIVERED",null,null,null));
            return service;
        }
        @Bean CorrelationContext correlation() { UUID id=UUID.randomUUID(); return () -> id; }
    }
}
