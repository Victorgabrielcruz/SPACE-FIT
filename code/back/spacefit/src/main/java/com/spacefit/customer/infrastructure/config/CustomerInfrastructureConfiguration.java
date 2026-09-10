package com.spacefit.customer.infrastructure.config;

import com.spacefit.customer.application.port.CustomerIdGenerator;
import com.spacefit.customer.application.port.CustomerEventIdGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.UUID;

/**
 * Configuração Spring que provê os beans de infraestrutura necessários à
 * camada de aplicação do módulo Customer, ligando os ports
 * {@link CustomerIdGenerator} e {@link CustomerEventIdGenerator} a
 * implementações baseadas em {@link UUID#randomUUID()}, e fornecendo um
 * {@link Clock} padrão quando nenhum outro já estiver configurado no
 * contexto.
 */
@Configuration(proxyBeanMethods = false)
public class CustomerInfrastructureConfiguration {

	/**
	 * Cria o gerador de identificadores de Customer baseado em UUID
	 * aleatório.
	 *
	 * @return o {@link CustomerIdGenerator} padrão
	 */
	@Bean
	CustomerIdGenerator customerIdGenerator() {
		return UUID::randomUUID;
	}

	/**
	 * Cria o gerador de identificadores de evento baseado em UUID aleatório.
	 *
	 * @return o {@link CustomerEventIdGenerator} padrão
	 */
	@Bean
	CustomerEventIdGenerator customerEventIdGenerator() {
		return UUID::randomUUID;
	}

	/**
	 * Cria um {@link Clock} UTC padrão, usado somente se nenhum outro bean
	 * {@link Clock} estiver presente no contexto da aplicação.
	 *
	 * @return o {@link Clock} do sistema em UTC
	 */
	@Bean
	@ConditionalOnMissingBean(Clock.class)
	Clock customerClock() {
		return Clock.systemUTC();
	}
}
