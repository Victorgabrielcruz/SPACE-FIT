package com.spacefit.identity.domain.recovery;

import com.spacefit.identity.domain.DomainValidationException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Original expiry and failure budget belong to the process, never to a code rotation. */
public final class PasswordRecoveryProcess {
    public static final Duration VALIDITY=Duration.ofMinutes(10);
    public enum State { OPEN, EXHAUSTED, CONSUMED }
    public enum Check { CONSUMED, INVALID, EXPIRED, TERMINAL }
    private final UUID id,principalId;
    private final Instant createdAt,expiresAt;
    private String protectedCode;
    private long codeVersion;
    private int failures;
    private Instant consumedAt;
    private boolean current;
    public PasswordRecoveryProcess(UUID id,UUID principalId,Instant createdAt,Instant expiresAt,
            String protectedCode,long codeVersion,int failures,Instant consumedAt,boolean current) {
        if(id==null||principalId==null||createdAt==null||expiresAt==null
                ||!createdAt.plus(VALIDITY).equals(expiresAt)||protectedCode==null
                ||!protectedCode.matches("\\{bcrypt\\}\\$2[aby]\\$12\\$[./A-Za-z0-9]{53}")
                ||codeVersion<1||failures<0||failures>5
                ||consumedAt!=null&&(failures==5||consumedAt.isBefore(createdAt)||!consumedAt.isBefore(expiresAt)))
            throw new DomainValidationException("Invalid recovery state");
        this.id=id;this.principalId=principalId;this.createdAt=createdAt;this.expiresAt=expiresAt;
        this.protectedCode=protectedCode;this.codeVersion=codeVersion;this.failures=failures;
        this.consumedAt=consumedAt;this.current=current;
    }
    public static PasswordRecoveryProcess create(UUID id,UUID principal,String protectedCode,Instant at) {
        return new PasswordRecoveryProcess(id,principal,at,at.plus(VALIDITY),protectedCode,1,0,null,true);
    }
    public boolean usable(Instant now) {return current&&state()==State.OPEN&&!now.isBefore(createdAt)&&now.isBefore(expiresAt);}
    public void rotate(String replacement,Instant now) {
        if(!usable(now)||replacement==null||!replacement.matches("\\{bcrypt\\}\\$2[aby]\\$12\\$[./A-Za-z0-9]{53}")) throw new DomainValidationException("Recovery process cannot rotate");
        long nextVersion=Math.addExact(codeVersion,1);protectedCode=replacement;codeVersion=nextVersion;
    }
    public Check consume(boolean matches,Instant now) {
        if(now.isBefore(createdAt)||!now.isBefore(expiresAt)) return Check.EXPIRED;
        if(!current||state()!=State.OPEN) return Check.TERMINAL;
        if(matches) {consumedAt=now;return Check.CONSUMED;}
        failures++;return Check.INVALID;
    }
    public State state() {return consumedAt!=null?State.CONSUMED:failures==5?State.EXHAUSTED:State.OPEN;}
    public void retire() {current=false;}
    public UUID id(){return id;} public UUID principalId(){return principalId;}
    public Instant createdAt(){return createdAt;} public Instant expiresAt(){return expiresAt;}
    public String protectedCode(){return protectedCode;} public long codeVersion(){return codeVersion;}
    public int failures(){return failures;} public Instant consumedAt(){return consumedAt;} public boolean current(){return current;}
    @Override public String toString(){return "PasswordRecoveryProcess["+id+",secret=REDACTED]";}
}
