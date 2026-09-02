package com.spacefit.identity.api.admin;

import com.spacefit.identity.api.common.AuthenticatedActorFactory;
import com.spacefit.identity.api.common.PageResponse;
import com.spacefit.identity.application.AuditApplicationService;
import com.spacefit.identity.application.model.AuditSearchCriteria;
import com.spacefit.identity.application.model.AuthenticatedIdentity;
import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.domain.audit.AuditAction;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@PreAuthorize("hasAuthority('AUDIT_READ')")
public class AdminAuditController {

	private final AuditApplicationService audit;

	public AdminAuditController(AuditApplicationService audit) {
		this.audit = audit;
	}

	@GetMapping
	public PageResponse<AuditLogResponse> search(@AuthenticationPrincipal AuthenticatedIdentity identity,
			@RequestParam(required = false) UUID userId,
			@RequestParam(required = false) AuditAction action,
			@RequestParam(required = false) String resourceType,
			@RequestParam(required = false) String resourceId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return PageResponse.from(audit.search(AuthenticatedActorFactory.from(identity),
				new AuditSearchCriteria(userId, action, resourceType, resourceId, from, to),
				new PageRequest(page, size)), AuditLogResponse::from);
	}
}
