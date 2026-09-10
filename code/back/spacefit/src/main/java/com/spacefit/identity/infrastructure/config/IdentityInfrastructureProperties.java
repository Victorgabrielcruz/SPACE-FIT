package com.spacefit.identity.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Arrays;

/**
 * Propriedades de configuração externa do módulo Identity, vinculadas ao prefixo
 * {@code spacefit.identity} (por exemplo, em {@code application.yml} ou variáveis de ambiente).
 *
 * <p>Agrupa duas famílias de configuração: {@link Login}, que define a política de bloqueio por
 * tentativas falhas de autenticação, e {@link BootstrapOwner}, que controla a criação segura do
 * primeiro usuário {@code OWNER} do sistema (ver {@link
 * com.spacefit.identity.infrastructure.bootstrap.FirstOwnerBootstrapRunner}). Cada propriedade
 * possui um getter/setter, sendo que os setters aplicam validações básicas para evitar valores
 * inconsistentes assim que a configuração é carregada pelo Spring Boot.</p>
 */
@ConfigurationProperties(prefix = "spacefit.identity")
public final class IdentityInfrastructureProperties {

	private final Login login = new Login();
	private final BootstrapOwner bootstrapOwner = new BootstrapOwner();

	/**
	 * Retorna as propriedades de política de login (tentativas máximas e duração de bloqueio).
	 *
	 * @return a configuração de login atual
	 */
	public Login getLogin() {
		return login;
	}

	/**
	 * Retorna as propriedades de bootstrap do primeiro usuário OWNER.
	 *
	 * @return a configuração de bootstrap do OWNER atual
	 */
	public BootstrapOwner getBootstrapOwner() {
		return bootstrapOwner;
	}

	/**
	 * Configuração da política de bloqueio de login por tentativas falhas consecutivas.
	 *
	 * <p>Define quantas tentativas de autenticação inválidas são toleradas antes de bloquear
	 * temporariamente o usuário, e por quanto tempo esse bloqueio permanece ativo. Os valores
	 * padrão ({@code maximumAttempts=5} e {@code lockDuration=15min}) podem ser sobrescritos via
	 * configuração externa.</p>
	 */
	public static final class Login {

		private int maximumAttempts = 5;
		private Duration lockDuration = Duration.ofMinutes(15);

		/**
		 * Retorna o número máximo de tentativas de login falhas permitidas antes do bloqueio.
		 *
		 * @return o número máximo de tentativas configurado (padrão: 5)
		 */
		public int getMaximumAttempts() {
			return maximumAttempts;
		}

		/**
		 * Define o número máximo de tentativas de login falhas permitidas antes do bloqueio.
		 *
		 * @param maximumAttempts número máximo de tentativas; deve ser um valor positivo
		 * @throws IllegalArgumentException se {@code maximumAttempts} for menor que 1
		 */
		public void setMaximumAttempts(int maximumAttempts) {
			if (maximumAttempts < 1) {
				throw new IllegalArgumentException("Maximum login attempts must be positive");
			}
			this.maximumAttempts = maximumAttempts;
		}

		/**
		 * Retorna a duração do bloqueio temporário aplicado após exceder o número máximo de
		 * tentativas de login falhas.
		 *
		 * @return a duração do bloqueio configurada (padrão: 15 minutos)
		 */
		public Duration getLockDuration() {
			return lockDuration;
		}

		/**
		 * Define a duração do bloqueio temporário aplicado após exceder o número máximo de
		 * tentativas de login falhas.
		 *
		 * @param lockDuration duração do bloqueio; deve ser não nula, positiva e diferente de
		 *        zero
		 * @throws IllegalArgumentException se {@code lockDuration} for {@code null}, zero ou
		 *         negativa
		 */
		public void setLockDuration(Duration lockDuration) {
			if (lockDuration == null || lockDuration.isZero() || lockDuration.isNegative()) {
				throw new IllegalArgumentException("Login lock duration must be positive");
			}
			this.lockDuration = lockDuration;
		}
	}

	/**
	 * Configuração do bootstrap seguro do primeiro usuário {@code OWNER} do sistema.
	 *
	 * <p>Permite habilitar/desabilitar o bootstrap e fornecer o e-mail e a senha inicial do
	 * OWNER. A senha é mantida como {@code char[]} (nunca {@link String}) para permitir sua
	 * limpeza explícita da memória via {@link #clearPassword()} assim que utilizada, reduzindo a
	 * janela de exposição do segredo em texto puro.</p>
	 */
	public static final class BootstrapOwner {

		private boolean enabled;
		private String email;
		private char[] password = new char[0];

		/**
		 * Indica se o bootstrap automático do primeiro OWNER está habilitado.
		 *
		 * @return {@code true} se o bootstrap deve ser executado na inicialização da aplicação
		 */
		public boolean isEnabled() {
			return enabled;
		}

		/**
		 * Define se o bootstrap automático do primeiro OWNER deve ser executado.
		 *
		 * @param enabled {@code true} para habilitar o bootstrap
		 */
		public void setEnabled(boolean enabled) {
			this.enabled = enabled;
		}

		/**
		 * Retorna o e-mail configurado para o primeiro usuário OWNER.
		 *
		 * @return o e-mail do OWNER a ser criado, ou {@code null} se não configurado
		 */
		public String getEmail() {
			return email;
		}

		/**
		 * Define o e-mail do primeiro usuário OWNER a ser criado.
		 *
		 * @param email e-mail do OWNER
		 */
		public void setEmail(String email) {
			this.email = email;
		}

		/**
		 * Retorna uma cópia defensiva da senha configurada para o primeiro OWNER.
		 *
		 * <p>Uma cópia é retornada (em vez da referência interna) para que o chamador possa
		 * manipular e depois zerar seu próprio array sem afetar o estado interno desta
		 * classe.</p>
		 *
		 * @return uma cópia do array de caracteres da senha configurada
		 */
		public char[] passwordCopy() {
			return password.clone();
		}

		/**
		 * Define a senha do primeiro OWNER a partir de um array de caracteres.
		 *
		 * <p>A senha anterior é zerada da memória antes da substituição. O array informado é
		 * copiado internamente e, em seguida, zerado no próprio parâmetro recebido, evitando que
		 * o chamador retenha uma cópia da senha em texto puro.</p>
		 *
		 * @param password novo valor da senha, como array de caracteres; pode ser {@code null},
		 *        caso em que a senha interna passa a ser um array vazio
		 */
		public void setPassword(char[] password) {
			clearPassword();
			this.password = password == null ? new char[0] : password.clone();
			if (password != null) {
				Arrays.fill(password, '\0');
			}
		}

		/**
		 * Zera da memória a senha atualmente armazenada, substituindo-a por um array vazio.
		 */
		public void clearPassword() {
			Arrays.fill(password, '\0');
			password = new char[0];
		}

		/**
		 * Retorna uma representação textual segura desta configuração, ocultando o e-mail e
		 * nunca expondo a senha em texto puro.
		 *
		 * @return representação textual com dados sensíveis mascarados
		 */
		@Override
		public String toString() {
			return "BootstrapOwner[enabled=" + enabled + ", email="
					+ (email == null || email.isBlank() ? "<unset>" : "[PROTECTED]")
					+ ", password=[PROTECTED]]";
		}
	}
}
