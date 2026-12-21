package com.coffeeshop.backend;

import com.coffeeshop.backend.service.EmailSender;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("prod")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:prod_email_sender_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "mocmien.email.enabled=false",
        "mocmien.email.sender=",
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm",
        "jwt.expiration=3600000",
        "mocmien.security.otp-hmac-key=test-otp-hmac-key"
})
class ProdEmailSenderContextTest {
    @Autowired ApplicationContext context;
    @Autowired(required = false) EmailSender emailSender;

    @Test
    void prodContextStartsWithExactlyOneDisabledSenderWhenSmtpIsOff() {
        assertNotNull(emailSender);
        assertEquals(1, Arrays.stream(context.getBeanNamesForType(EmailSender.class)).count());
        assertEquals("DisabledEmailSender", emailSender.getClass().getSimpleName());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> emailSender.sendPasswordResetOtp("user@example.test", "123456"));
        assertEquals(0, context.getBeansOfType(com.coffeeshop.backend.service.MockEmailSender.class).size());
    }
}
