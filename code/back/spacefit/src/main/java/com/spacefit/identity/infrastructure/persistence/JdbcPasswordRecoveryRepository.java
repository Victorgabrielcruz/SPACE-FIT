package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.application.port.PasswordRecoveryRepository;
import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.recovery.*;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.infrastructure.security.RecoveryCodeProtection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Repository
public class JdbcPasswordRecoveryRepository implements PasswordRecoveryRepository {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final RecoveryCodeProtection protection;
    private final Clock testClock;
    @Autowired
    public JdbcPasswordRecoveryRepository(JdbcTemplate jdbc,PlatformTransactionManager manager,RecoveryCodeProtection protection){
        this(jdbc,manager,protection,null);
    }
    /** Controlled time seam for repository integration tests, never an HTTP input. */
    JdbcPasswordRecoveryRepository(JdbcTemplate jdbc,PlatformTransactionManager manager,
            RecoveryCodeProtection protection,Clock testClock){
        this.jdbc=jdbc;this.tx=new TransactionTemplate(manager);this.protection=protection;this.testClock=testClock;
    }
    private static final RowMapper<PasswordRecoveryProcess> PROCESS=(rs,row)->new PasswordRecoveryProcess(
            rs.getObject("id",UUID.class),rs.getObject("principal_id",UUID.class),rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("expires_at").toInstant(),rs.getString("code_hash"),rs.getLong("code_version"),
            rs.getInt("failures"),rs.getTimestamp("consumed_at")==null?null:rs.getTimestamp("consumed_at").toInstant(),rs.getBoolean("is_current"));
    @Override public Issue issue(NormalizedEmail identity,UUID intentionId) {
        Objects.requireNonNull(identity);Objects.requireNonNull(intentionId);
        Issue[] issued=new Issue[1];
        try{return tx.execute(s->{issued[0]=issueLocked(identity,intentionId);return issued[0];});}
        catch(RuntimeException|Error failure){if(issued[0]!=null)issued[0].close();throw failure;}
    }
    private Issue issueLocked(NormalizedEmail identity,UUID intentionId) {
        var principals=jdbc.query("select id from identity.app_user where lower(email)=? and active=true for update",
                (rs,row)->rs.getObject(1,UUID.class),identity.value());
        if(principals.isEmpty())return new Issue(IssueStatus.UNKNOWN_IDENTITY,null,null);
        UUID principal=principals.getFirst();
        jdbc.update("insert into identity.recovery_identity(principal_id) values(?) on conflict do nothing",principal);
        lock(principal);
        var prior=jdbc.query("""
                select i.id,i.process_id,i.issued_at,i.code_version,p.expires_at,i.principal_id
                from identity.recovery_intention i join identity.recovery_process p on p.id=i.process_id where i.id=?
                """,(rs,row)->{
                    if(!principal.equals(rs.getObject("principal_id",UUID.class)))throw new DomainValidationException("Recovery intention identity conflict");
                    return new Receipt(rs.getObject("id",UUID.class),rs.getObject("process_id",UUID.class),
                            rs.getTimestamp("issued_at").toInstant(),rs.getTimestamp("expires_at").toInstant(),rs.getLong("code_version"));
                },intentionId);
        if(!prior.isEmpty())return new Issue(IssueStatus.REPLAY,prior.getFirst(),null);
        var current=jdbc.query("select * from identity.recovery_process where principal_id=? and is_current for update",PROCESS,principal)
                .stream().findFirst().orElse(null);
        Instant at=now();
        IssueStatus denied=denied(principal,current,at);
        if(denied!=null)return new Issue(denied,null,null);
        RecoveryCode code=protection.generateDistinct(current==null?null:current.protectedCode());
        try {
            String encoded=protection.protect(code);
            // BCrypt may be slow; decide validity/quota at the current authoritative time, not before hashing.
            at=now();denied=denied(principal,current,at);
            if(denied!=null){code.close();return new Issue(denied,null,null);}
            if(current==null||!at.isBefore(current.expiresAt())) {
                if(current!=null)jdbc.update("update identity.recovery_process set is_current=false where id=?",current.id());
                current=PasswordRecoveryProcess.create(UUID.randomUUID(),principal,encoded,at);
                jdbc.update("""
                        insert into identity.recovery_process(id,principal_id,created_at,expires_at,code_hash,code_version,failures,is_current)
                        values(?,?,?,?,?,1,0,true)
                        """,current.id(),principal,stamp(at),stamp(current.expiresAt()),encoded);
            }else{current.rotate(encoded,at);save(current);}
            jdbc.update("""
                    insert into identity.recovery_intention(id,principal_id,process_id,code_version,issued_at) values(?,?,?,?,?)
                    """,intentionId,principal,current.id(),current.codeVersion(),stamp(at));
            return new Issue(IssueStatus.ISSUED,new Receipt(intentionId,current.id(),at,current.expiresAt(),current.codeVersion()),code);
        }catch(RuntimeException|Error failure){code.close();throw failure;}
    }
    private IssueStatus denied(UUID principal,PasswordRecoveryProcess process,Instant at) {
        if(process!=null&&at.isBefore(process.expiresAt())&&!process.usable(at))return IssueStatus.TERMINAL;
        var last=jdbc.queryForObject("select max(issued_at) from identity.recovery_intention where principal_id=?",Timestamp.class,principal);
        if(last!=null&&at.isBefore(last.toInstant().plusSeconds(60)))return IssueStatus.LIMITED;
        Integer count=jdbc.queryForObject("""
                select count(*) from identity.recovery_intention where principal_id=? and issued_at>?
                """,Integer.class,principal,stamp(at.minusSeconds(900)));
        return count>=3?IssueStatus.LIMITED:null;
    }
    @Override public PasswordRecoveryProcess.Check consume(UUID processId,RecoveryCode code) {
        Objects.requireNonNull(code);
        return tx.execute(s->{
            var initial=process(processId).orElse(null);
            if(initial==null)return PasswordRecoveryProcess.Check.TERMINAL;
            var eligible=jdbc.query("select id from identity.app_user where id=? and active=true for update",
                    (rs,row)->rs.getObject(1,UUID.class),initial.principalId());
            if(eligible.isEmpty())return PasswordRecoveryProcess.Check.TERMINAL;
            lock(initial.principalId());
            var current=process(processId).orElseThrow();
            Instant at=now();
            if(!current.usable(at))return current.consume(false,at);
            boolean matches=protection.matches(code,current.protectedCode());
            // Re-read DB wall clock after comparison, so work begun just before expiry cannot consume late.
            var result=current.consume(matches,now());save(current);return result;
        });
    }
    @Override public Optional<Snapshot> snapshot(UUID id){return process(id).map(p->new Snapshot(p.id(),p.principalId(),p.createdAt(),p.expiresAt(),p.failures(),p.codeVersion(),p.state(),p.consumedAt(),p.current()));}
    private Optional<PasswordRecoveryProcess> process(UUID id){return jdbc.query("select * from identity.recovery_process where id=?",PROCESS,id).stream().findFirst();}
    private void lock(UUID principal){jdbc.queryForObject("select principal_id from identity.recovery_identity where principal_id=? for update",UUID.class,principal);}
    private void save(PasswordRecoveryProcess p){jdbc.update("""
            update identity.recovery_process set code_hash=?,code_version=?,failures=?,consumed_at=? where id=?
            """,p.protectedCode(),p.codeVersion(),p.failures(),p.consumedAt()==null?null:stamp(p.consumedAt()),p.id());}
    private Instant now(){return (testClock==null?jdbc.queryForObject("select clock_timestamp()",Timestamp.class).toInstant():testClock.instant()).truncatedTo(ChronoUnit.MICROS);}
    private static Timestamp stamp(Instant at){return Timestamp.from(at);}
}
