package com.spacefit.shared;

/** Technical audit boundary implemented and owned by Identity. */
public interface AuditApi {

	void record(AuditCommand command);
}
