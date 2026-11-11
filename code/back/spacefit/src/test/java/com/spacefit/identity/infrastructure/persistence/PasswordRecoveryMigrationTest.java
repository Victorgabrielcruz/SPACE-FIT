package com.spacefit.identity.infrastructure.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class PasswordRecoveryMigrationTest {
    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("recovery_upgrade").withUsername("spacefit").withPassword("spacefit_test");
    @Test void additiveUpgradePreservesExistingIdentityAndCreatesNoRecoveryOrSessionChanges() {
        var data=new DriverManagerDataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());
        Flyway.configure().dataSource(data).locations("classpath:db/migration/identity").target("202611041220").load().migrate();
        var jdbc=new JdbcTemplate(data);UUID user=UUID.randomUUID();
        jdbc.update("insert into identity.app_user(id,email,password_hash,active,created_at,updated_at) values (?,?,'historical-synthetic-verifier',true,now(),now())",user,user+"@example.test");
        var previous=jdbc.queryForMap("select * from identity.app_user where id=?",user);
        Flyway.configure().dataSource(data).locations("classpath:db/migration/identity").load().migrate();
        assertEquals(previous,jdbc.queryForMap("select * from identity.app_user where id=?",user));
        for(String table:new String[]{"recovery_identity","recovery_process","recovery_intention"})
            assertEquals(0,jdbc.queryForObject("select count(*) from identity."+table,Integer.class));
        assertEquals(18,jdbc.queryForObject("select count(*) from flyway_schema_history where success",Integer.class));
    }
}
