package com.spacefit.identity.application;

import com.spacefit.identity.application.model.OwnerBootstrapCommand;
import com.spacefit.identity.application.model.OwnerBootstrapResult;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Caso de uso responsável por criar o primeiro usuário "owner" (proprietário)
 * da aplicação durante a inicialização do sistema (bootstrap). Este processo é
 * idempotente: se já existir um owner ativo, nenhuma ação é realizada além de
 * informar o status correspondente.
 */
@Service
public class BootstrapFirstOwner {

	private final UserRepository users;
	private final RoleRepository roles;
	private final PasswordHashingPort passwordHashing;
	private final AuditApplicationService audit;
	private final UuidGenerator uuidGenerator;
	private final Clock clock;

	/**
	 * Cria o caso de uso de bootstrap do primeiro owner com suas dependências.
	 *
	 * @param users           porta de persistência de usuários
	 * @param roles           porta de persistência de papéis (roles)
	 * @param passwordHashing porta responsável por gerar o hash seguro da senha
	 * @param audit           serviço de auditoria usado para registrar a criação do owner
	 * @param uuidGenerator   gerador de identificadores únicos
	 * @param clock           relógio utilizado para carimbar os instantes de criação
	 */
	public BootstrapFirstOwner(UserRepository users, RoleRepository roles, PasswordHashingPort passwordHashing,
			AuditApplicationService audit, UuidGenerator uuidGenerator, Clock clock) {
		this.users = users;
		this.roles = roles;
		this.passwordHashing = passwordHashing;
		this.audit = audit;
		this.uuidGenerator = uuidGenerator;
		this.clock = clock;
	}

	/**
	 * Executa o processo de bootstrap do primeiro owner, criando-o somente se o
	 * recurso estiver habilitado e ainda não existir nenhum owner ativo.
	 * <p>
	 * Fluxo de negócio:
	 * <ol>
	 *   <li>Se o bootstrap estiver desabilitado, retorna {@code DISABLED} sem executar nada;</li>
	 *   <li>Valida se os dados obrigatórios (e-mail, senha, id de correlação) foram informados;</li>
	 *   <li>Se já existir um owner ativo, retorna {@code ALREADY_EXISTS};</li>
	 *   <li>Caso contrário, garante que o e-mail não esteja em uso, localiza o papel OWNER ativo,
	 *       cria o usuário com senha criptografada, persiste-o e registra o evento de auditoria.</li>
	 * </ol>
	 *
	 * @param command comando contendo os dados necessários para o bootstrap
	 *                (se está habilitado, e-mail, senha e id de correlação)
	 * @return o resultado do bootstrap, indicando se foi criado, se já existia
	 *         um owner ou se o recurso estava desabilitado, junto com o id do
	 *         owner quando aplicável
	 * @throws BootstrapConfigurationException se o bootstrap estiver habilitado
	 *                                          mas faltar e-mail, senha ou id de
	 *                                          correlação (HTTP 500, erro de configuração)
	 * @throws EmailAlreadyRegisteredException se já existir um usuário cadastrado
	 *                                          com o e-mail informado (HTTP 409 Conflict)
	 * @throws RoleNotFoundException           se o papel OWNER não estiver
	 *                                          cadastrado no sistema (HTTP 500,
	 *                                          erro de configuração/dados)
	 */
	@Transactional
	public OwnerBootstrapResult bootstrap(OwnerBootstrapCommand command) {
		if (!command.enabled()) {
			return new OwnerBootstrapResult(OwnerBootstrapResult.Status.DISABLED, null);
		}
		if (command.email() == null || command.email().isBlank() || command.password() == null
				|| command.correlationId() == null) {
			throw new BootstrapConfigurationException("Owner bootstrap requires email, password and correlation id");
		}
		if (users.existsActiveOwner()) {
			return new OwnerBootstrapResult(OwnerBootstrapResult.Status.ALREADY_EXISTS, null);
		}
		NormalizedEmail email = NormalizedEmail.of(command.email());
		if (users.findByEmail(email).isPresent()) {
			throw new EmailAlreadyRegisteredException();
		}
		Role ownerRole = roles.findByCode(RoleCode.OWNER)
				.orElseThrow(() -> new RoleNotFoundException(RoleCode.OWNER));
		ownerRole.requireActive();
		char[] rawPassword = command.password().copy();
		PasswordHash hash;
		try {
			hash = passwordHashing.encode(rawPassword);
		} finally {
			Arrays.fill(rawPassword, '\0');
			command.password().close();
		}
		UUID ownerId = uuidGenerator.generate();
		User owner = User.createManaged(ownerId, email, hash, Set.of(ownerRole), clock.instant());
		users.save(owner);
		audit.record(null, AuditAction.OWNER_BOOTSTRAPPED, "USER", ownerId.toString(), command.correlationId(),
				Map.of("ownerUserId", ownerId.toString()));
		return new OwnerBootstrapResult(OwnerBootstrapResult.Status.CREATED, ownerId);
	}
}
		if (!command.enabled()) {
			return new OwnerBootstrapResult(OwnerBootstrapResult.Status.DISABLED, null);
		}
		if (command.email() == null || command.email().isBlank() || command.password() == null
				|| command.correlationId() == null) {
			throw new BootstrapConfigurationException("Owner bootstrap requires email, password and correlation id");
		}
		if (users.existsActiveOwner()) {
			return new OwnerBootstrapResult(OwnerBootstrapResult.Status.ALREADY_EXISTS, null);
		}
		NormalizedEmail email = NormalizedEmail.of(command.email());
		if (users.findByEmail(email).isPresent()) {
			throw new EmailAlreadyRegisteredException();
		}
		Role ownerRole = roles.findByCode(RoleCode.OWNER)
				.orElseThrow(() -> new RoleNotFoundException(RoleCode.OWNER));
		ownerRole.requireActive();
		char[] rawPassword = command.password().copy();
		PasswordHash hash;
		try {
			hash = passwordHashing.encode(rawPassword);
		} finally {
			Arrays.fill(rawPassword, '\0');
			command.password().close();
		}
		UUID ownerId = uuidGenerator.generate();
		User owner = User.createManaged(ownerId, email, hash, Set.of(ownerRole), clock.instant());
		users.save(owner);
		audit.record(null, AuditAction.OWNER_BOOTSTRAPPED, "USER", ownerId.toString(), command.correlationId(),
				Map.of("ownerUserId", ownerId.toString()));
		return new OwnerBootstrapResult(OwnerBootstrapResult.Status.CREATED, ownerId);
	}
}
