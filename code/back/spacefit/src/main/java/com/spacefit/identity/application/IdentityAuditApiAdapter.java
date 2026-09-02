package com.spacefit.identity.application;

import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class IdentityAuditApiAdapter implements AuditApi {

	private final AuditApplicationService audit;

	public IdentityAuditApiAdapter(AuditApplicationService audit) {
		this.audit = audit;
	}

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
