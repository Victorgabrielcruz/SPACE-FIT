package com.spacefit.identity.infrastructure.bootstrap;

import com.spacefit.identity.application.BootstrapFirstOwner;
import com.spacefit.identity.application.model.OwnerBootstrapCommand;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.infrastructure.config.IdentityInfrastructureProperties;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * {@link ApplicationRunner} de infraestrutura responsável pelo bootstrap seguro do primeiro
 * usuário {@code OWNER} do sistema SPACE-FIT.
 *
 * <p>Esta classe é executada uma única vez durante a inicialização do contexto Spring, com a
 * menor prioridade possível ({@link Ordered#LOWEST_PRECEDENCE}), garantindo que o restante da
 * aplicação já esteja totalmente inicializado antes do bootstrap. Ela lê as credenciais do
 * primeiro OWNER a partir de {@link IdentityInfrastructureProperties} (tipicamente fornecidas por
 * variáveis de ambiente ou segredos externos, nunca hardcoded) e delega a criação efetiva do
 * usuário ao caso de uso de aplicação {@link BootstrapFirstOwner}.</p>
 *
 * <p>Cuidados de segurança adotados: a senha em texto puro é mantida apenas como {@code char[]}
 * (nunca como {@link String}) e é zerada da memória ({@link Arrays#fill(char[], char)}) tanto em
 * caso de sucesso quanto de falha, minimizando a janela de exposição do segredo. Caso o bootstrap
 * esteja desabilitado via configuração, nenhuma ação é executada além da limpeza de segredos
 * pendentes.</p>
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
final class FirstOwnerBootstrapRunner implements ApplicationRunner {

	private final BootstrapFirstOwner bootstrapFirstOwner;
	private final UuidGenerator uuidGenerator;
	private final IdentityInfrastructureProperties properties;

	/**
	 * Cria o runner de bootstrap com suas dependências de aplicação e configuração.
	 *
	 * @param bootstrapFirstOwner caso de uso responsável por criar o primeiro usuário OWNER
	 * @param uuidGenerator gerador de identificadores únicos usado para o novo usuário
	 * @param properties propriedades de infraestrutura contendo os dados do bootstrap
	 */
	FirstOwnerBootstrapRunner(BootstrapFirstOwner bootstrapFirstOwner, UuidGenerator uuidGenerator,
			IdentityInfrastructureProperties properties) {
		this.bootstrapFirstOwner = bootstrapFirstOwner;
		this.uuidGenerator = uuidGenerator;
		this.properties = properties;
	}

	/**
	 * Executa o bootstrap do primeiro OWNER durante a inicialização da aplicação, caso esteja
	 * habilitado nas propriedades de configuração.
	 *
	 * <p>Se o bootstrap estiver desabilitado, apenas garante que eventuais senhas configuradas
	 * sejam removidas da memória. Se estiver habilitado, invoca {@link BootstrapFirstOwner} com um
	 * {@link OwnerBootstrapCommand} contendo e-mail, senha (envolvida em {@link PasswordInput}) e
	 * um novo identificador gerado, assegurando a limpeza da senha em texto puro ao final.</p>
	 *
	 * @param args argumentos de linha de comando da aplicação, não utilizados por este runner
	 */
	@Override
	public void run(ApplicationArguments args) {
		IdentityInfrastructureProperties.BootstrapOwner bootstrap = properties.getBootstrapOwner();
		if (!bootstrap.isEnabled()) {
			bootstrap.clearPassword();
			return;
		}

		char[] rawPassword = bootstrap.passwordCopy();
		try {
			try (PasswordInput password = new PasswordInput(rawPassword)) {
				bootstrapFirstOwner.bootstrap(new OwnerBootstrapCommand(true, bootstrap.getEmail(), password,
						uuidGenerator.generate()));
			}
		} finally {
			Arrays.fill(rawPassword, '\0');
			bootstrap.clearPassword();
		}
	}
}
