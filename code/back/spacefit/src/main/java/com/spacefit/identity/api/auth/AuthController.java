package com.spacefit.identity.api.auth;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import com.spacefit.identity.application.AuthenticationService;
import com.spacefit.identity.application.RegisterCustomerAccount;
import com.spacefit.identity.application.model.LoginCommand;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.UUID;

/**
 * Controller REST público responsável pelos fluxos de autenticação do módulo {@code identity}:
 * emissão de token CSRF, registro de novos clientes, consulta de status de registro, login,
 * logout e consulta da sessão autenticada atual.
 *
 * <p>Diferente dos controllers administrativos, este controller não exige permissões especiais
 * na maioria dos endpoints, pois trata das operações de acesso público ao e-commerce SPACE-FIT
 * (cadastro e autenticação de clientes).</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
public final class AuthController {

	private final RegisterCustomerAccount registration;
	private final AuthenticationService authentication;
	private final CorrelationIdResolver correlationIds;

	/**
	 * Cria o controller injetando os serviços de aplicação de registro e autenticação, além do
	 * resolvedor de identificadores de correlação.
	 *
	 * @param registration serviço de aplicação responsável pelo registro de novos clientes
	 * @param authentication serviço de aplicação responsável por login, logout e consulta de sessão
	 * @param correlationIds componente responsável por resolver/gerar o identificador de
	 *                       correlação usado em requisições e respostas
	 */
	public AuthController(RegisterCustomerAccount registration, AuthenticationService authentication,
			CorrelationIdResolver correlationIds) {
		this.registration = registration;
		this.authentication = authentication;
		this.correlationIds = correlationIds;
	}

	/**
	 * Emite um token CSRF válido para a sessão atual, necessário para autorizar operações de
	 * escrita subsequentes (login, registro etc.) quando a proteção CSRF do Spring Security está
	 * habilitada.
	 *
	 * <p>Endpoint: {@code GET /api/v1/auth/csrf}. Não requer autenticação.</p>
	 *
	 * @param csrfToken token CSRF resolvido automaticamente pelo Spring Security para a requisição
	 *                  atual
	 * @return {@link ResponseEntity} contendo o {@link CsrfResponse} com o token, nome do cabeçalho
	 *         e nome do parâmetro esperados; resposta HTTP 200 (OK), sempre sem cache
	 */
	@GetMapping("/csrf")
	public ResponseEntity<CsrfResponse> csrf(CsrfToken csrfToken) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(CsrfResponse.from(csrfToken));
	}

	/**
	 * Registra um novo cliente no sistema, iniciando o fluxo de criação de conta.
	 *
	 * <p>Endpoint: {@code POST /api/v1/auth/register}. Não requer autenticação. A senha recebida é
	 * mantida em um {@link PasswordInput} descartável, sendo zerada da memória imediatamente após
	 * o uso.</p>
	 *
	 * @param request corpo da requisição contendo e-mail, senha, nome completo e telefone do
	 *                novo cliente
	 * @param correlationHeader identificador de correlação opcional enviado pelo cliente no
	 *                          cabeçalho {@code X-Correlation-ID}; caso ausente, um novo
	 *                          identificador é gerado
	 * @return {@link ResponseEntity} contendo o {@link CustomerRegistrationResponse} com o status
	 *         do registro criado, o cabeçalho {@code Location} apontando para o recurso de status
	 *         e o cabeçalho de correlação; resposta HTTP 202 (Accepted) indicando que o registro
	 *         foi aceito para processamento assíncrono, 400 (Bad Request) para dados inválidos e
	 *         409 (Conflict) caso o e-mail já esteja cadastrado
	 */
	@PostMapping("/register")
	public ResponseEntity<CustomerRegistrationResponse> register(@Valid @RequestBody RegisterCustomerRequest request,
			@RequestHeader(value = CorrelationIdResolver.HEADER_NAME, required = false) String correlationHeader) {
		UUID correlationId = correlationIds.resolve(correlationHeader);
		try (PasswordInput password = password(request.password())) {
			RegisterCustomerCommand command = new RegisterCustomerCommand(request.email(), password,
					request.fullName(), request.phone(), correlationId);
			CustomerRegistrationResponse response = CustomerRegistrationResponse.from(registration.register(command));
			return ResponseEntity.status(HttpStatus.ACCEPTED)
					.location(java.net.URI.create("/api/v1/auth/registrations/" + response.userId()))
					.header(CorrelationIdResolver.HEADER_NAME, correlationId.toString())
					.cacheControl(CacheControl.noStore())
					.body(response);
		}
	}

	/**
	 * Consulta o status atual de um processo de registro de cliente previamente iniciado.
	 *
	 * <p>Endpoint: {@code GET /api/v1/auth/registrations/{userId}}. Não requer autenticação.</p>
	 *
	 * @param userId identificador do usuário/registro cujo status será consultado
	 * @return {@link ResponseEntity} contendo o {@link CustomerRegistrationResponse} atual;
	 *         resposta HTTP 200 (OK) em caso de sucesso e 404 (Not Found) caso o registro não
	 *         exista
	 */
	@GetMapping("/registrations/{userId}")
	public ResponseEntity<CustomerRegistrationResponse> registrationStatus(@PathVariable UUID userId) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(CustomerRegistrationResponse.from(registration.status(userId)));
	}

	/**
	 * Autentica um usuário a partir de e-mail e senha, criando uma sessão autenticada.
	 *
	 * <p>Endpoint: {@code POST /api/v1/auth/login}. Não requer autenticação prévia. A senha
	 * recebida é mantida em um {@link PasswordInput} descartável, sendo zerada da memória
	 * imediatamente após o uso.</p>
	 *
	 * @param request corpo da requisição contendo e-mail e senha do usuário
	 * @param correlationHeader identificador de correlação opcional enviado pelo cliente no
	 *                          cabeçalho {@code X-Correlation-ID}; caso ausente, um novo
	 *                          identificador é gerado
	 * @return {@link ResponseEntity} contendo o {@link AuthSessionResponse} com os dados da sessão
	 *         criada e o cabeçalho de correlação; resposta HTTP 200 (OK) em caso de sucesso, 400
	 *         (Bad Request) para dados inválidos, 401 (Unauthorized) para credenciais inválidas e
	 *         423 (Locked) caso a conta esteja bloqueada
	 */
	@PostMapping("/login")
	public ResponseEntity<AuthSessionResponse> login(@Valid @RequestBody LoginRequest request,
			@RequestHeader(value = CorrelationIdResolver.HEADER_NAME, required = false) String correlationHeader) {
		UUID correlationId = correlationIds.resolve(correlationHeader);
		try (PasswordInput password = password(request.password())) {
			AuthSessionResponse response = AuthSessionResponse.from(authentication.login(
					new LoginCommand(request.email(), password, correlationId)));
			return ResponseEntity.ok()
					.header(CorrelationIdResolver.HEADER_NAME, correlationId.toString())
					.cacheControl(CacheControl.noStore())
					.body(response);
		}
	}

	/**
	 * Encerra a sessão autenticada atual do usuário.
	 *
	 * <p>Endpoint: {@code POST /api/v1/auth/logout}. Requer que o usuário esteja autenticado
	 * (sessão válida); a invalidação da sessão é delegada ao {@link AuthenticationService}.</p>
	 *
	 * @return {@link ResponseEntity} sem corpo; resposta HTTP 204 (No Content) indicando que a
	 *         sessão foi encerrada com sucesso, sempre sem cache
	 */
	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		authentication.logout();
		return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
	}

	/**
	 * Consulta os dados da sessão autenticada atual, incluindo identificação do usuário, roles e
	 * permissões efetivas.
	 *
	 * <p>Endpoint: {@code GET /api/v1/auth/session}. Retorna dados mesmo para sessões anônimas,
	 * indicando {@code authenticated=false} nesse caso.</p>
	 *
	 * @return {@link ResponseEntity} contendo o {@link AuthSessionResponse} da sessão atual;
	 *         resposta HTTP 200 (OK), sempre sem cache
	 */
	@GetMapping("/session")
	public ResponseEntity<AuthSessionResponse> session() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(AuthSessionResponse.from(authentication.getCurrentSession()));
	}

	/**
	 * Converte a senha em texto puro recebida na requisição em um {@link PasswordInput}
	 * descartável, garantindo que o array de caracteres original seja zerado da memória
	 * imediatamente após a cópia.
	 *
	 * @param value senha em texto puro recebida no corpo da requisição
	 * @return novo {@link PasswordInput} contendo a cópia segura da senha
	 */
	private static PasswordInput password(String value) {
		char[] characters = value.toCharArray();
		try {
			return new PasswordInput(characters);
		} finally {
			Arrays.fill(characters, '\0');
		}
	}
}
