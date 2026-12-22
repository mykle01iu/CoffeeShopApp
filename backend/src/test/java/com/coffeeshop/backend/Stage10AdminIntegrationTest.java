package com.coffeeshop.backend;

import com.coffeeshop.backend.entity.AppConfig;
import com.coffeeshop.backend.repository.AppConfigRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Stage10AdminIntegrationTest {
    private static final String TEST_JWT_KEY="MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm";
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r){r.add("jwt.secret",()->TEST_JWT_KEY);}
    @Autowired MockMvc mvc;
    @Autowired AppConfigRepository configs;

    @Test void publicAppConfigIsAvailableWithoutSecrets() throws Exception{
        AppConfig config=new AppConfig();config.setId(1);config.setStoreName("Mộc Miên");configs.save(config);
        mvc.perform(get("/api/app-config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.storeName").value("Mộc Miên"))
                .andExpect(jsonPath("$.jwtSecret").doesNotExist())
                .andExpect(jsonPath("$.smtpPassword").doesNotExist());
    }

    @Test void adminStatisticsEndpointRemainsAvailable() throws Exception{
        mvc.perform(get("/api/admin/statistics")).andExpect(status().isUnauthorized());
    }
}
