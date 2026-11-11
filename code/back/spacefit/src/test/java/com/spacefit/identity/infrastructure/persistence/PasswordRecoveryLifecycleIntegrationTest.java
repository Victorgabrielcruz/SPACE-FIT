package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.application.port.PasswordRecoveryRepository.*;
import com.spacefit.identity.domain.recovery.*;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.infrastructure.security.RecoveryCodeProtection;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringBootTest(properties={"spring.docker.compose.enabled=false","spacefit.messaging.dispatch-interval=1h"})
class PasswordRecoveryLifecycleIntegrationTest {
    @Container @ServiceConnection static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("recovery_lifecycle").withUsername("spacefit").withPassword("spacefit_test");
    @Autowired JdbcTemplate jdbc;
    @Autowired RecoveryCodeProtection protection;
    @Autowired PasswordEncoder encoder;
    JdbcPasswordRecoveryRepository first,second;
    DataSourceTransactionManager manager;
    MutableClock clock;
    UUID principal;
    NormalizedEmail email;
    Instant origin=Instant.parse("2026-11-06T00:00:00Z");
    @BeforeEach void setup() {
        principal=UUID.randomUUID();email=NormalizedEmail.of(principal+"@example.test");clock=new MutableClock(origin);
        jdbc.update("insert into identity.app_user(id,email,password_hash,active,created_at,updated_at) values (?,?,'synthetic-history',true,now(),now())",principal,email.value());
        var one=source();var two=source();manager=new DataSourceTransactionManager(one);
        first=new JdbcPasswordRecoveryRepository(new JdbcTemplate(one),manager,protection,clock);
        second=new JdbcPasswordRecoveryRepository(new JdbcTemplate(two),new DataSourceTransactionManager(two),protection,clock);
    }
    @Test void secureCodeAndStableIntentionRetryDoNotExposeOrReconstructPlaintext() {
        UUID intent=UUID.randomUUID();
        long now=System.currentTimeMillis();UUID session=UUID.randomUUID();
        jdbc.update("""
                insert into identity.spring_session(primary_id,session_id,creation_time,last_access_time,
                max_inactive_interval,expiry_time,principal_name) values(?,?,?,?,3600,?,?)
                """,session.toString(),UUID.randomUUID().toString(),now,now,now+3600000,principal.toString());
        try(var issue=first.issue(email,intent)) {
            assertEquals(IssueStatus.ISSUED,issue.status());
            char[] raw=issue.code().orElseThrow().copy();
            try {
                assertEquals(8,raw.length);for(char c:raw)assertTrue(c>='0'&&c<='9');
                String encoded=jdbc.queryForObject("select code_hash from identity.recovery_process where id=?",String.class,receipt(issue).processId());
                assertTrue(encoded.startsWith("{bcrypt}$2"));assertTrue(encoded.contains("$12$"));
                assertFalse(encoded.contains(new String(raw)));
                assertFalse(issue.toString().contains(new String(raw)));assertFalse(issue.code().orElseThrow().toString().contains(new String(raw)));
            }finally{Arrays.fill(raw,'\0');}
            clock.set(origin.plusSeconds(1));
            try(var replay=second.issue(NormalizedEmail.of("  "+email.value().toUpperCase(Locale.ROOT)+"  "),intent)) {
                assertEquals(IssueStatus.REPLAY,replay.status());assertEquals(receipt(issue),receipt(replay));assertTrue(replay.code().isEmpty());
            }
            assertEquals(1,count("select count(*) from identity.recovery_intention where principal_id=?",principal));
            assertEquals("synthetic-history",jdbc.queryForObject("select password_hash from identity.app_user where id=?",String.class,principal));
            assertEquals(0,count("select failed_login_attempts from identity.app_user where id=?",principal));
            assertEquals(1,count("select count(*) from identity.spring_session where primary_id=?",session.toString()));
        }
    }
    @Test void rotationInvalidatesPreviousCodeWithoutRenewingExpiryOrFailureBudget() {
        try(var initial=first.issue(email,UUID.randomUUID());var old=copy(initial);var bad=wrong(old)) {
            UUID process=receipt(initial).processId();clock.set(origin.plusSeconds(1));
            assertEquals(PasswordRecoveryProcess.Check.INVALID,first.consume(process,bad));
            clock.set(origin.plusSeconds(60));
            try(var rotation=second.issue(email,UUID.randomUUID());var newest=copy(rotation)) {
                assertEquals(process,receipt(rotation).processId());assertEquals(origin.plusSeconds(600),receipt(rotation).expiresAt());
                assertEquals(1,first.snapshot(process).orElseThrow().failures());
                assertFalse(same(old,newest));
                clock.set(origin.plusSeconds(61));assertEquals(PasswordRecoveryProcess.Check.INVALID,first.consume(process,old));
                assertEquals(2,second.snapshot(process).orElseThrow().failures());
                assertEquals(PasswordRecoveryProcess.Check.CONSUMED,second.consume(process,newest));
                assertEquals(PasswordRecoveryProcess.Check.TERMINAL,first.consume(process,newest));
                clock.set(origin.plusSeconds(120));try(var denied=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.TERMINAL,denied.status());}
            }
        }
    }
    @Test void fifthFailureExhaustsSharedProcessAndNewProcessWaitsOriginalTenMinutes() {
        try(var issue=first.issue(email,UUID.randomUUID());var bad=wrong(issue.code().orElseThrow())) {
            UUID process=receipt(issue).processId();clock.set(origin.plusSeconds(1));
            for(int i=0;i<5;i++)assertEquals(PasswordRecoveryProcess.Check.INVALID,(i%2==0?first:second).consume(process,bad));
            assertEquals(5,first.snapshot(process).orElseThrow().failures());
            assertEquals(PasswordRecoveryProcess.State.EXHAUSTED,first.snapshot(process).orElseThrow().state());
            assertEquals(PasswordRecoveryProcess.Check.TERMINAL,second.consume(process,issue.code().orElseThrow()));
            clock.set(origin.plusSeconds(599));try(var denied=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.TERMINAL,denied.status());}
            clock.set(origin.plusSeconds(600));try(var next=second.issue(email,UUID.randomUUID())) {
                assertEquals(IssueStatus.ISSUED,next.status());assertNotEquals(process,receipt(next).processId());
                assertEquals(0,first.snapshot(receipt(next).processId()).orElseThrow().failures());
                assertFalse(first.snapshot(process).orElseThrow().current());
            }
            assertTrue(jdbc.queryForObject("select active from identity.app_user where id=?",Boolean.class,principal));
        }
    }
    @Test void minimumIntervalHasExactMicrosecondBoundaryAndDenialDoesNotExtendIt() {
        try(var initial=first.issue(email,UUID.randomUUID())) {
            clock.set(origin.plusSeconds(60).minusNanos(1000));try(var denied=second.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.LIMITED,denied.status());}
            clock.set(origin.plusSeconds(60));try(var accepted=second.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.ISSUED,accepted.status());}
            clock.set(origin.plusSeconds(61));try(var denied=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.LIMITED,denied.status());}
            clock.set(origin.plusSeconds(120));try(var accepted=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.ISSUED,accepted.status());}
            assertEquals(3,count("select count(*) from identity.recovery_intention where principal_id=?",principal));
        }
    }
    @Test void rollingQuotaSurvivesProcessReplacementAndBoundaryIsNotFixedWindow() {
        try(var a=first.issue(email,UUID.randomUUID())) {
            UUID old=receipt(a).processId();clock.set(origin.plusSeconds(60));try(var b=second.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.ISSUED,b.status());}
            clock.set(origin.plusSeconds(120));try(var c=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.ISSUED,c.status());}
            clock.set(origin.plusSeconds(600));try(var d=second.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.LIMITED,d.status());}
            clock.set(origin.plusSeconds(900).minusNanos(1000));try(var d=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.LIMITED,d.status());}
            clock.set(origin.plusSeconds(900));try(var d=second.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.ISSUED,d.status());assertNotEquals(old,receipt(d).processId());}
            clock.set(origin.plusSeconds(959));try(var e=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.LIMITED,e.status());}
            clock.set(origin.plusSeconds(960));try(var e=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.ISSUED,e.status());}
            assertEquals(5,count("select count(*) from identity.recovery_intention where principal_id=?",principal));
        }
    }
    @Test void twoRepositoriesWithIndependentConnectionsSerializeSameAndDifferentIntentions() throws Exception {
        UUID intention=UUID.randomUUID();CountDownLatch start=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var a=pool.submit(()->{await(start);return first.issue(email,intention);});
            var b=pool.submit(()->{await(start);return second.issue(email,intention);});start.countDown();
            try(var one=a.get(20,TimeUnit.SECONDS);var two=b.get(20,TimeUnit.SECONDS)) {
                assertEquals(Set.of(IssueStatus.ISSUED,IssueStatus.REPLAY),Set.of(one.status(),two.status()));assertEquals(receipt(one),receipt(two));
            }
        }
        clock.set(origin.plusSeconds(60));try(var b=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.ISSUED,b.status());}
        clock.set(origin.plusSeconds(120));CountDownLatch again=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var a=pool.submit(()->{await(again);return first.issue(email,UUID.randomUUID());});
            var b=pool.submit(()->{await(again);return second.issue(email,UUID.randomUUID());});again.countDown();
            try(var one=a.get(20,TimeUnit.SECONDS);var two=b.get(20,TimeUnit.SECONDS)){assertEquals(Set.of(IssueStatus.ISSUED,IssueStatus.LIMITED),Set.of(one.status(),two.status()));}
        }
        assertEquals(1,count("select count(*) from identity.recovery_process where principal_id=? and is_current",principal));
        assertEquals(3,count("select count(*) from identity.recovery_intention where principal_id=?",principal));
    }
    @Test void concurrentConsumptionHasOneWinnerAndRollbackPreservesSingleUse() throws Exception {
        try(var issue=first.issue(email,UUID.randomUUID());var code=copy(issue)) {
            UUID process=receipt(issue).processId();clock.set(origin.plusSeconds(1));
            assertThrows(IllegalStateException.class,()->new TransactionTemplate(manager).execute(s->{assertEquals(PasswordRecoveryProcess.Check.CONSUMED,first.consume(process,code));throw new IllegalStateException("synthetic rollback");}));
            assertEquals(PasswordRecoveryProcess.State.OPEN,first.snapshot(process).orElseThrow().state());
            CountDownLatch start=new CountDownLatch(1);
            try(var pool=Executors.newFixedThreadPool(2)) {
                var a=pool.submit(()->{await(start);return first.consume(process,code);});var b=pool.submit(()->{await(start);return second.consume(process,code);});start.countDown();
                assertEquals(Set.of(PasswordRecoveryProcess.Check.CONSUMED,PasswordRecoveryProcess.Check.TERMINAL),Set.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS)));
            }
        }
    }
    @Test void exactExpiryAndExpiryReachedDuringSlowComparisonBothRejectConsumption() {
        try(var issue=first.issue(email,UUID.randomUUID());var code=copy(issue)) {
            UUID process=receipt(issue).processId();clock.set(origin.plusSeconds(599));
            var slow=new RecoveryCodeProtection(encoder){@Override public boolean matches(RecoveryCode candidate,String hash){boolean value=super.matches(candidate,hash);clock.set(origin.plusSeconds(600));return value;}};
            var data=source();var repository=new JdbcPasswordRecoveryRepository(new JdbcTemplate(data),new DataSourceTransactionManager(data),slow,clock);
            assertEquals(PasswordRecoveryProcess.Check.EXPIRED,repository.consume(process,code));
            assertEquals(PasswordRecoveryProcess.State.OPEN,first.snapshot(process).orElseThrow().state());
            assertEquals(PasswordRecoveryProcess.Check.EXPIRED,second.consume(process,code));
            assertNull(first.snapshot(process).orElseThrow().consumedAt());
        }
    }
    @Test void unavailableAuthoritativeControlFailsClosedForIssuanceAndConsumption() {
        try(var issue=first.issue(email,UUID.randomUUID());var code=copy(issue)) {
            UUID process=receipt(issue).processId();clock.set(origin.plusSeconds(60));
            jdbc.execute("alter table identity.recovery_identity rename to recovery_identity_unavailable");
            try {
                assertThrows(DataAccessException.class,()->first.issue(email,UUID.randomUUID()));
                assertThrows(DataAccessException.class,()->second.consume(process,code));
            }finally{jdbc.execute("alter table identity.recovery_identity_unavailable rename to recovery_identity");}
            assertEquals(1,count("select count(*) from identity.recovery_intention where principal_id=?",principal));
            assertEquals(PasswordRecoveryProcess.State.OPEN,first.snapshot(process).orElseThrow().state());
        }
    }
    @Test void concurrentDeactivationIsRevalidatedAfterPrincipalLockWithoutChangingRecoveryOrSessions() throws Exception {
        try(var issue=first.issue(email,UUID.randomUUID());var code=copy(issue)) {
            UUID process=receipt(issue).processId();clock.set(origin.plusSeconds(60));
            CountDownLatch changed=new CountDownLatch(1),release=new CountDownLatch(1);
            try(var pool=Executors.newFixedThreadPool(3)) {
                var holder=pool.submit(()->new TransactionTemplate(manager).execute(s->{
                    new JdbcTemplate(manager.getDataSource()).update("update identity.app_user set active=false where id=?",principal);
                    changed.countDown();await(release);return true;}));
                assertTrue(changed.await(10,TimeUnit.SECONDS));
                var consume=pool.submit(()->second.consume(process,code));
                var emit=pool.submit(()->first.issue(email,UUID.randomUUID()));
                try {assertThrows(TimeoutException.class,()->consume.get(200,TimeUnit.MILLISECONDS));assertThrows(TimeoutException.class,()->emit.get(200,TimeUnit.MILLISECONDS));}
                finally {release.countDown();}
                holder.get(20,TimeUnit.SECONDS);
                assertEquals(PasswordRecoveryProcess.Check.TERMINAL,consume.get(20,TimeUnit.SECONDS));
                try(var denied=emit.get(20,TimeUnit.SECONDS)){assertEquals(IssueStatus.UNKNOWN_IDENTITY,denied.status());}
            }
            assertEquals(PasswordRecoveryProcess.State.OPEN,first.snapshot(process).orElseThrow().state());
            assertEquals(1,count("select count(*) from identity.recovery_intention where principal_id=?",principal));
            assertEquals(0,count("select count(*) from identity.spring_session where principal_name=?",principal.toString()));
        }
    }
    @Test void constraintsProtectBudgetOriginalDeadlineUniqueCurrentAndAppendOnlyQuota() {
        try(var issue=first.issue(email,UUID.randomUUID())) {
            UUID process=receipt(issue).processId();
            assertThrows(DataAccessException.class,()->jdbc.update("update identity.recovery_process set failures=6 where id=?",process));
            assertThrows(DataAccessException.class,()->jdbc.update("update identity.recovery_process set expires_at=expires_at+interval '1 minute' where id=?",process));
            assertThrows(DataAccessException.class,()->jdbc.update("update identity.recovery_process set code_hash='plaintext' where id=?",process));
            assertThrows(DataAccessException.class,()->jdbc.update("delete from identity.recovery_intention where id=?",receipt(issue).intentionId()));
            assertThrows(DataAccessException.class,()->jdbc.update("update identity.recovery_intention set issued_at=issued_at+interval '1 hour' where id=?",receipt(issue).intentionId()));
            assertThrows(DataAccessException.class,()->jdbc.update("""
                    insert into identity.recovery_process select ?,principal_id,created_at,expires_at,code_hash,code_version,failures,consumed_at,true
                    from identity.recovery_process where id=?
                    """,UUID.randomUUID(),process));
        }
    }
    @Test void issuanceRollbackDoesNotConsumeQuotaOrLeaveAnotherCurrentProcess() {
        assertThrows(IllegalStateException.class,()->new TransactionTemplate(manager).execute(s->{try(var issue=first.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.ISSUED,issue.status());}throw new IllegalStateException("synthetic rollback");}));
        assertEquals(0,count("select count(*) from identity.recovery_intention where principal_id=?",principal));
        assertEquals(0,count("select count(*) from identity.recovery_process where principal_id=?",principal));
        try(var issue=second.issue(email,UUID.randomUUID())){assertEquals(IssueStatus.ISSUED,issue.status());}
    }
    private DriverManagerDataSource source(){return new DriverManagerDataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());}
    private static Receipt receipt(Issue issue){return issue.receipt().orElseThrow();}
    private static RecoveryCode copy(Issue issue){return new RecoveryCode(issue.code().orElseThrow().copy());}
    private static RecoveryCode wrong(RecoveryCode code){char[] value=code.copy();try{value[0]=(char)('0'+(value[0]-'0'+1)%10);return new RecoveryCode(value);}finally{Arrays.fill(value,'\0');}}
    private static boolean same(RecoveryCode one,RecoveryCode two){char[] a=one.copy(),b=two.copy();try{return Arrays.equals(a,b);}finally{Arrays.fill(a,'\0');Arrays.fill(b,'\0');}}
    private int count(String sql,Object... values){return jdbc.queryForObject(sql,Integer.class,values);}
    private static void await(CountDownLatch latch){try{if(!latch.await(20,TimeUnit.SECONDS))throw new IllegalStateException("Timeout");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}}
    static class MutableClock extends Clock {
        final AtomicReference<Instant> value;
        MutableClock(Instant at){value=new AtomicReference<>(at);}void set(Instant at){value.set(at);}
        @Override public ZoneId getZone(){return ZoneOffset.UTC;}@Override public Clock withZone(ZoneId zone){return this;}@Override public Instant instant(){return value.get();}
    }
}
