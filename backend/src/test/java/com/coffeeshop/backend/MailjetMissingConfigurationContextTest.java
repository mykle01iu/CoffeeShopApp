package com.coffeeshop.backend;

import com.coffeeshop.backend.service.DisabledEmailSender;
import com.coffeeshop.backend.service.EmailSender;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@ActiveProfiles("prod")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mailjet_missing_config_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "mocmien.email.mailjet.enabled=true",
        "mocmien.email.mailjet.api-key=",
        "mocmien.email.mailjet.secret-key=",
        "mocmien.email.mailjet.sender-email=",
        "mocmien.email.brevo.enabled=true",
        "mocmien.email.brevo.api-key=unused",
        "mocmien.email.brevo.sender-email=unused@example.test",
        "mocmien.email.enabled=true",
        "spring.mail.host=smtp.example.test",
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm",
        "jwt.expiration=3600000",
        "mocmien.security.otp-hmac-key=test-otp-hmac-key"
})
class MailjetMissingConfigurationContextTest {
    @Autowired ApplicationContext context;
    @Autowired EmailSender emailSender;

    @Test
    void enabledButIncompleteMailjetDoesNotFallbackToAnotherProvider() {
        assertEquals(1, Arrays.stream(context.getBeanNamesForType(EmailSender.class)).count());
        assertInstanceOf(DisabledEmailSender.class, emailSender);
    }
}
