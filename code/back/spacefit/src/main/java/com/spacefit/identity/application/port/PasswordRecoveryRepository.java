package com.spacefit.identity.application.port;

import com.spacefit.identity.domain.recovery.*;
import com.spacefit.identity.domain.user.NormalizedEmail;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Isolated lifecycle, not an endpoint, reset command or delivery service. */
public interface PasswordRecoveryRepository {
    enum IssueStatus { ISSUED, REPLAY, LIMITED, TERMINAL, UNKNOWN_IDENTITY }
    record Receipt(UUID intentionId,UUID processId,Instant issuedAt,Instant expiresAt,long codeVersion) {}
    /** Stored state only: OPEN is not proof of time-validity or permission. Only atomic consume decides. */
    record Snapshot(UUID processId,UUID principalId,Instant createdAt,Instant expiresAt,int failures,
            long codeVersion,PasswordRecoveryProcess.State state,Instant consumedAt,boolean current) {}
    final class Issue implements AutoCloseable {
        private final IssueStatus status;
        private final Receipt receipt;
        private final RecoveryCode code;
        public Issue(IssueStatus status,Receipt receipt,RecoveryCode code){this.status=status;this.receipt=receipt;this.code=code;}
        public IssueStatus status(){return status;} public Optional<Receipt> receipt(){return Optional.ofNullable(receipt);}
        /** New issuance only. Retry cannot reconstruct plaintext from its hash. Caller must close. */
        public Optional<RecoveryCode> code(){return Optional.ofNullable(code);}
        @Override public void close(){if(code!=null)code.close();}
        @Override public String toString(){return "RecoveryIssue["+status+",secret=REDACTED]";}
    }
    Issue issue(NormalizedEmail identity,UUID intentionId);
    PasswordRecoveryProcess.Check consume(UUID processId,RecoveryCode code);
    Optional<Snapshot> snapshot(UUID processId);
}
