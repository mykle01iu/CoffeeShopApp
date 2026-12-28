package com.coffeeshop.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.junit.jupiter.api.Assertions.*;

/** Opt-in against the dedicated disposable localhost instance only; never accepts an external URL. */
@EnabledIfSystemProperty(named = "sepay.mysql.review", matches = "true")
@ActiveProfiles("prod")
class SePayMySqlReviewTest extends SePayIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired Environment environment;

    @DynamicPropertySource static void isolatedMySql(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:mysql://127.0.0.1:33079/sepay_review?sslMode=DISABLED");
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        registry.add("spring.datasource.username", () -> "root");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("mocmien.email.sender", () -> "");
        registry.add("mocmien.email.enabled", () -> "false");
    }

    @Test void productionProfileValidatesMigratedMySql8Schema() {
        assertTrue(jdbc.queryForObject("select version()",String.class).startsWith("8.0."));
        assertEquals(33079,jdbc.queryForObject("select @@port",Integer.class));
        assertEquals("sepay_review",jdbc.queryForObject("select database()",String.class));
        assertEquals("validate",environment.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertTrue(java.util.Arrays.asList(environment.getActiveProfiles()).contains("prod"));
        assertEquals("InnoDB",jdbc.queryForObject("select engine from information_schema.tables where table_schema=database() and table_name='sepay_transactions'",String.class));
        assertEquals(1,jdbc.queryForObject("select count(*) from information_schema.statistics where table_schema=database() and table_name='orders' and index_name='uk_orders_payment_code' and non_unique=0",Integer.class));
    }
}
