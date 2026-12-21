package com.coffeeshop.backend;

import com.coffeeshop.backend.service.EmailSender;
import com.coffeeshop.backend.service.SmtpEmailSender;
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
        "spring.datasource.url=jdbc:h2:mem:prod_smtp_sender_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "mocmien.email.enabled=true",
        "mocmien.email.sender=",
        "spring.mail.host=smtp.example.test",
        "spring.mail.port=1025",
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm",
        "jwt.expiration=3600000",
        "mocmien.security.otp-hmac-key=test-otp-hmac-key"
})
class ProdSmtpEmailSenderContextTest {
    @Autowired ApplicationContext context;
    @Autowired EmailSender emailSender;

    @Test
    void prodContextUsesExactlyOneSmtpSenderWhenConfigured() {
        assertEquals(1, Arrays.stream(context.getBeanNamesForType(EmailSender.class)).count());
        assertInstanceOf(SmtpEmailSender.class, emailSender);
    }
}
