package com.spacefit.identity.infrastructure.config;

import com.spacefit.identity.application.port.UuidGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

/**
 * Configuração de infraestrutura do módulo Identity responsável por expor os beans técnicos
 * (portas de saída simples e parâmetros de configuração) necessários pela camada de aplicação.
 *
 * <p>Esta classe habilita {@link IdentityInfrastructureProperties} como
 * {@code @ConfigurationProperties} e disponibiliza, via {@link Bean}, implementações padrão para
 * portas como {@link UuidGenerator} e para parâmetros de política de login (máximo de tentativas
 * e duração do bloqueio), lidos das propriedades externas. Por usar
 * {@code proxyBeanMethods = false}, os métodos de fábrica não geram proxies CGLIB, favorecendo
 * inicialização mais rápida em um contexto onde não há necessidade de semântica de singleton entre
 * chamadas diretas de métodos {@code @Bean}.</p>
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(IdentityInfrastructureProperties.class)
public class IdentityInfrastructureConfiguration {

	/**
	 * Fornece um {@link Clock} UTC padrão para o módulo Identity, usado para carimbar datas de
	 * criação/atualização e cálculos de expiração (por exemplo, bloqueio temporário de login).
	 *
	 * <p>Só é registrado caso nenhum outro bean {@link Clock} já exista no contexto
	 * ({@link ConditionalOnMissingBean}), permitindo substituição em testes.</p>
	 *
	 * @return um {@link Clock} baseado no fuso horário UTC do sistema
	 */
	@Bean
	@ConditionalOnMissingBean(Clock.class)
	Clock identityClock() {
		return Clock.systemUTC();
	}

	/**
	 * Fornece a implementação padrão da porta {@link UuidGenerator}, baseada em
	 * {@link UUID#randomUUID()}.
	 *
	 * @return um gerador de identificadores únicos aleatórios (UUID v4)
	 */
	@Bean
	UuidGenerator uuidGenerator() {
		return UUID::randomUUID;
	}

	/**
	 * Expõe o número máximo de tentativas de login falhas permitidas antes do bloqueio temporário
	 * da conta, lido de {@link IdentityInfrastructureProperties.Login}.
	 *
	 * @param properties propriedades de infraestrutura do módulo Identity
	 * @return o número máximo de tentativas de login configurado
	 */
	@Bean
	Integer maximumAttempts(IdentityInfrastructureProperties properties) {
		return properties.getLogin().getMaximumAttempts();
	}

	/**
	 * Expõe a duração do bloqueio temporário aplicado a um usuário após exceder o número máximo
	 * de tentativas de login falhas, lida de {@link IdentityInfrastructureProperties.Login}.
	 *
	 * @param properties propriedades de infraestrutura do módulo Identity
	 * @return a duração do bloqueio de login configurada
	 */
	@Bean
	Duration lockDuration(IdentityInfrastructureProperties properties) {
		return properties.getLogin().getLockDuration();
	}
}
