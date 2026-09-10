package com.spacefit.identity.application;

import com.spacefit.identity.application.model.CustomerRegistrationView;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.messaging.CustomerRegistrationRequestedPayload;
import com.spacefit.messaging.RegistrationMessageTypes;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Caso de uso responsável pelo autoatendimento de registro de novos clientes
 * (customers) na plataforma SPACE-FIT. Cria o usuário em estado pendente e
 * publica uma mensagem assíncrona solicitando a criação do cadastro de
 * cliente propriamente dito em outro módulo (bounded context de clientes).
 */
@Service
public class RegisterCustomerAccount {

	private final UserRepository users;
	private final RoleRepository roles;
	private final PasswordHashingPort passwordHashing;
	private final BusinessMessagePublisher messages;
	private final UuidGenerator uuidGenerator;
	private final Clock clock;

	/**
	 * Cria o caso de uso de registro de conta de cliente com suas dependências.
	 *
	 * @param users           porta de persistência de usuários
	 * @param roles           porta de persistência de papéis (roles)
	 * @param passwordHashing porta responsável por gerar o hash seguro da senha
	 * @param messages        publicador de mensagens de negócio usado para
	 *                        notificar outros módulos sobre o novo registro
	 * @param uuidGenerator   gerador de identificadores únicos
	 * @param clock           relógio utilizado para carimbar os instantes de criação
	 */
	public RegisterCustomerAccount(UserRepository users, RoleRepository roles, PasswordHashingPort passwordHashing,
			BusinessMessagePublisher messages, UuidGenerator uuidGenerator, Clock clock) {
		this.users = users;
		this.roles = roles;
		this.passwordHashing = passwordHashing;
		this.messages = messages;
		this.uuidGenerator = uuidGenerator;
		this.clock = clock;
	}

	/**
	 * Registra uma nova conta de cliente (customer). Valida a unicidade do
	 * e-mail, localiza o papel CUSTOMER ativo, cria o usuário em estado
	 * pendente de aprovação/ativação e publica um evento assíncrono solicitando
	 * a criação do cadastro completo do cliente em outro módulo.
	 *
	 * @param command comando contendo e-mail, senha, nome completo, telefone e
	 *                id de correlação para o novo registro
	 * @return a projeção do registro de cliente recém-criado, com o status
	 *         atual do processo de registro
	 * @throws EmailAlreadyRegisteredException se já existir um usuário
	 *                                          cadastrado com o e-mail informado
	 *                                          (HTTP 409 Conflict)
	 * @throws RoleNotFoundException           se o papel CUSTOMER não estiver
	 *                                          cadastrado no sistema (HTTP 500,
	 *                                          erro de configuração/dados)
	 */
	@Transactional
	public CustomerRegistrationView register(RegisterCustomerCommand command) {
		NormalizedEmail email = NormalizedEmail.of(command.email());
		if (users.findByEmail(email).isPresent()) {
			throw new EmailAlreadyRegisteredException();
		}
		Role customerRole = roles.findByCode(RoleCode.CUSTOMER)
				.orElseThrow(() -> new RoleNotFoundException(RoleCode.CUSTOMER));
		customerRole.requireActive();
		char[] rawPassword = command.password().copy();
		PasswordHash passwordHash;
		try {
			passwordHash = passwordHashing.encode(rawPassword);
		} finally {
			java.util.Arrays.fill(rawPassword, '\0');
			command.password().close();
		}
		Instant now = clock.instant();
		User user = User.registerCustomerPending(uuidGenerator.generate(), email, passwordHash, customerRole, now);
		users.save(user);
		messages.publish(RegistrationMessageTypes.CUSTOMER_REGISTRATION_REQUESTED,
				RegistrationMessageTypes.VERSION, command.correlationId(), user.id(),
				new CustomerRegistrationRequestedPayload(user.id(), command.fullName(), command.phone()));
		return new CustomerRegistrationView(user.id(), user.id(), null, user.customerRegistrationStatus());
	}

	/**
	 * Consulta o status atual do processo de registro de um cliente,
	 * identificado pelo id de usuário.
	 *
	 * @param userId identificador do usuário associado ao registro de cliente
	 * @return a projeção do registro de cliente com o status atual
	 * @throws CustomerRegistrationNotFoundException se não existir usuário com
	 *                                                o id informado ou se o
	 *                                                usuário encontrado não
	 *                                                possuir o papel CUSTOMER
	 *                                                (HTTP 404 Not Found)
	 */
	@Transactional(readOnly = true)
	public CustomerRegistrationView status(UUID userId) {
		User user = users.findById(userId).orElseThrow(CustomerRegistrationNotFoundException::new);
		if (!user.hasRole(RoleCode.CUSTOMER)) {
			throw new CustomerRegistrationNotFoundException();
		}
		return new CustomerRegistrationView(user.id(), user.id(), user.customerId(),
				user.customerRegistrationStatus());
	}
}
