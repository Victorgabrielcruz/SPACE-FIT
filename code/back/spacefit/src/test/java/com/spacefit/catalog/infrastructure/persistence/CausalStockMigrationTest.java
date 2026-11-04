package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.stock.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class CausalStockMigrationTest {
    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("causal_upgrade").withUsername("spacefit").withPassword("spacefit_test");
    static JdbcTemplate jdbc; static UUID variant=UUID.randomUUID(),historicId=UUID.randomUUID(),historicCause=UUID.randomUUID();
    static Map<String,Object> historical;
    @BeforeAll static void upgradeWithRealLegacyLedger() {
        var flyway=Flyway.configure().dataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword())
                .locations("classpath:db/migration/catalog").target("202609091010").load();
        flyway.migrate();jdbc=new JdbcTemplate(new DriverManagerDataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword()));
        UUID category=UUID.randomUUID(),product=UUID.randomUUID();
        jdbc.update("insert into catalog.category(id,name,normalized_name,active,created_at,updated_at) values (?,'synthetic','synthetic',true,now(),now())",category);
        jdbc.update("""
                insert into catalog.product(id,category_id,name,price,active,featured,created_at,updated_at)
                values (?,?,'synthetic',10,true,false,now(),now())
                """,product,category);
        jdbc.update("""
                insert into catalog.product_variant(id,product_id,sku,color,size,cost,active)
                values (?,?,'CAUSAL-TEST','black','M',1,true)
                """,variant,product);
        insert(historicId,StockMovementType.RETURN,"ORDER",historicCause,null,1,3,4,0,0,"legacy physical return");
        // Even duplicate old references are legitimate historical input to the additive migration.
        insert(UUID.randomUUID(),StockMovementType.RETURN,"ORDER",historicCause,null,1,4,5,0,0,"legacy physical return");
        historical=jdbc.queryForMap("select * from catalog.stock_movement where id=?",historicId);
        Flyway.configure().dataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword())
                .locations("classpath:db/migration/catalog").load().migrate();
    }
    @Test void upgradePreservesAllHistoricalValuesAndAppendOnlyProtection() {
        var row=jdbc.queryForMap("select * from catalog.stock_movement where id=?",historicId);
        historical.forEach((key,value)->assertEquals(value,row.get(key),key));
        assertEquals(false,row.get("causal_effect"));assertNull(row.get("original_movement_id"));
        assertThrows(DataAccessException.class,()->jdbc.update("update catalog.stock_movement set reason='rewrite' where id=?",historicId));
        assertThrows(DataAccessException.class,()->jdbc.update("delete from catalog.stock_movement where id=?",historicId));
        var restored=StockMovement.restore(historicId,variant,StockMovementType.RETURN,1,3,4,0,0,"ORDER",historicCause,
                "legacy physical return",null,Instant.now(),null);
        assertEquals("ORDER",CatalogPersistenceMapper.toDomain(new StockMovementEntity(restored)).referenceType());
    }
    @Test void eachCausalTypePersistsAndMapsWithoutLosingOriginalSaleReference() {
        UUID original=sale(),cancel=UUID.randomUUID(),reversal=UUID.randomUUID();
        var movement=StockMovement.causal(reversal,variant,StockMovementType.ONLINE_SALE_REVERSAL,2,3,5,0,0,
                StockReference.cancellation(cancel),original,null,null,Instant.now());
        try(var factory=new org.hibernate.cfg.Configuration().addAnnotatedClass(StockMovementEntity.class)
                .setProperty("hibernate.connection.url",POSTGRES.getJdbcUrl())
                .setProperty("hibernate.connection.username",POSTGRES.getUsername())
                .setProperty("hibernate.connection.password",POSTGRES.getPassword())
                .setProperty("hibernate.hbm2ddl.auto","validate").buildSessionFactory()) {
            try(var session=factory.openSession()) {
                var tx=session.beginTransaction();session.persist(new StockMovementEntity(movement));tx.commit();
            }
            try(var session=factory.openSession()) {
                var mapped=CatalogPersistenceMapper.toDomain(session.find(StockMovementEntity.class,reversal));
                assertEquals(original,mapped.originalMovementId());assertEquals(cancel,mapped.referenceId());
            }
        }
        assertEquals(original,jdbc.queryForObject("select original_movement_id from catalog.stock_movement where id=?",UUID.class,reversal));
        UUID exchange=UUID.randomUUID(),returned=UUID.randomUUID();
        insert(UUID.randomUUID(),StockMovementType.EXCHANGE_FULFILLMENT,"EXCHANGE",exchange,null,2,5,3,2,0,null);
        insert(UUID.randomUUID(),StockMovementType.RETURN,"RETURN_ITEM",returned,null,1,3,4,0,0,"SELLABLE inspection");
        for(var type:List.of(StockMovementType.EXCHANGE_FULFILLMENT,StockMovementType.RETURN)) {
            var cause=type==StockMovementType.RETURN?StockReference.returnItem(returned):StockReference.exchange(exchange);
            var value=StockMovement.causal(UUID.randomUUID(),variant,type,type==StockMovementType.RETURN?1:2,
                    type==StockMovementType.RETURN?3:5,type==StockMovementType.RETURN?4:3,
                    type==StockMovementType.RETURN?0:2,0,cause,null,type==StockMovementType.RETURN?"inspection":null,null,Instant.now());
            assertEquals(type,CatalogPersistenceMapper.toDomain(new StockMovementEntity(value)).type());
        }
    }
    @Test void databaseRejectsWrongMissingOrDuplicateCauses() {
        UUID original=sale();
        assertThrows(DataAccessException.class,()->insert(UUID.randomUUID(),StockMovementType.RETURN,"ORDER",UUID.randomUUID(),null,1,3,4,0,0,"generic"));
        assertThrows(DataAccessException.class,()->insert(UUID.randomUUID(),StockMovementType.ONLINE_SALE_REVERSAL,"CANCELLATION",UUID.randomUUID(),null,2,3,5,0,0,null));
        assertThrows(DataAccessException.class,()->insert(UUID.randomUUID(),StockMovementType.ONLINE_SALE_REVERSAL,"CANCELLATION",UUID.randomUUID(),historicId,2,3,5,0,0,null));
        assertThrows(DataAccessException.class,()->insert(UUID.randomUUID(),StockMovementType.EXCHANGE_FULFILLMENT,"ORDER",UUID.randomUUID(),null,2,5,3,2,0,null));
        insert(UUID.randomUUID(),StockMovementType.ONLINE_SALE_REVERSAL,"CANCELLATION",UUID.randomUUID(),original,2,3,5,0,0,null);
        assertThrows(DataAccessException.class,()->insert(UUID.randomUUID(),StockMovementType.ONLINE_SALE_REVERSAL,"CANCELLATION",UUID.randomUUID(),original,2,3,5,0,0,null));
        UUID cause=UUID.randomUUID();insert(UUID.randomUUID(),StockMovementType.RETURN,"RETURN_ITEM",cause,null,1,3,4,0,0,"inspection");
        assertThrows(DataAccessException.class,()->insert(UUID.randomUUID(),StockMovementType.RETURN,"RETURN_ITEM",cause,null,1,3,4,0,0,"inspection"));
    }
    @Test void concurrentCausalInsertHasOneWinnerEvenWithDifferentRequestIds() throws Exception {
        UUID cause=UUID.randomUUID();CountDownLatch start=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            Callable<Boolean> insert=()->{start.await();try{insert(UUID.randomUUID(),StockMovementType.EXCHANGE_FULFILLMENT,
                    "EXCHANGE",cause,null,2,5,3,2,0,null);return true;}catch(DataAccessException duplicate){return false;}};
            var one=pool.submit(insert);var two=pool.submit(insert);start.countDown();
            assertNotEquals(one.get(15,TimeUnit.SECONDS),two.get(15,TimeUnit.SECONDS));
        }
        assertEquals(1,jdbc.queryForObject("select count(*) from catalog.stock_movement where reference_id=?",Integer.class,cause));
    }
    static UUID sale(){UUID id=UUID.randomUUID();insert(id,StockMovementType.ONLINE_SALE,"ORDER",UUID.randomUUID(),null,2,5,3,2,0,null);return id;}
    static void insert(UUID id,StockMovementType type,String reference,UUID cause,UUID original,long quantity,
            long before,long after,long reservedBefore,long reservedAfter,String reason){
        // Before upgrade, this column does not exist yet.
        if(original==null && type==StockMovementType.RETURN && jdbc.queryForObject("""
                select count(*) from information_schema.columns where table_schema='catalog'
                and table_name='stock_movement' and column_name='original_movement_id'
                """,Integer.class)==0) {
            jdbc.update("""
                    insert into catalog.stock_movement(id,product_variant_id,type,quantity,previous_quantity,new_quantity,
                    previous_reserved_quantity,new_reserved_quantity,reference_type,reference_id,reason,created_at)
                    values(?,?,?,?,?,?,?,?,?,?,?,now())
                    """,id,variant,type.name(),quantity,before,after,reservedBefore,reservedAfter,reference,cause,reason);
        }else jdbc.update("""
                insert into catalog.stock_movement(id,product_variant_id,type,quantity,previous_quantity,new_quantity,
                previous_reserved_quantity,new_reserved_quantity,reference_type,reference_id,reason,original_movement_id,created_at)
                values(?,?,?,?,?,?,?,?,?,?,?,?,now())
                """,id,variant,type.name(),quantity,before,after,reservedBefore,reservedAfter,reference,cause,reason,original);
    }
}
