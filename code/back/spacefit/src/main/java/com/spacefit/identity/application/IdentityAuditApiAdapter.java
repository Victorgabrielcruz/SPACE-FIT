package com.spacefit.identity.application;

import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Adaptador que implementa a API compartilhada {@link AuditApi} (contrato
 * exposto entre módulos do monólito modular) delegando a gravação dos eventos
 * de auditoria para o {@link AuditApplicationService} interno do módulo
 * {@code identity}. Permite que outros módulos do sistema (ex.: catálogo,
 * pedidos) registrem eventos de auditoria sem depender diretamente das
 * classes internas de {@code identity}.
 */
@Service
public class IdentityAuditApiAdapter implements AuditApi {

	private final AuditApplicationService audit;

	/**
	 * Cria o adaptador com o serviço de auditoria interno a ser utilizado.
	 *
	 * @param audit serviço de aplicação responsável por persistir os eventos de auditoria
	 */
	public IdentityAuditApiAdapter(AuditApplicationService audit) {
		this.audit = audit;
	}

	/**
	 * Traduz um comando de auditoria vindo de outro módulo (representado de
	 * forma genérica por {@link AuditCommand}) para o modelo interno do módulo
	 * {@code identity} e delega o registro ao serviço de auditoria.
	 *
	 * @param command comando de auditoria contendo ator, ação, recurso afetado,
	 *                id de correlação e metadados
	 * @throws DomainValidationException se o comando for {@code null} ou se a
	 *                                    ação informada não corresponder a
	 *                                    nenhum valor válido de {@link AuditAction}
	 */
	@Override
	public void record(AuditCommand command) {
		if (command == null) {
			throw new DomainValidationException("Audit command is required");
		}
		AuditAction action;
		try {
			action = AuditAction.valueOf(command.action().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new DomainValidationException("Unsupported audit action: " + command.action());
		}
		audit.record(command.actorId(), action, command.resourceType(), command.resourceId(),
				command.correlationId(), command.metadata());
	}
}
