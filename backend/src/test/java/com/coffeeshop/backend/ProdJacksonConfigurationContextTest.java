package com.coffeeshop.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Loads the real main application.properties; test resources otherwise shadow that file. */
@ActiveProfiles("prod")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:prod_jackson_config_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm",
        "jwt.expiration=3600000",
        "mocmien.security.otp-hmac-key=test-otp-hmac-key"
})
@TestPropertySource(locations = "file:src/main/resources/application.properties")
class ProdJacksonConfigurationContextTest {
    @Autowired ApplicationContext context;
    @Autowired JsonMapper jsonMapper;

    @Test
    void productionPropertiesBindWithJackson3AndIsolatedDatabase() {
        assertNotNull(context);
        assertNotNull(jsonMapper);
    }
}
