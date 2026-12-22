package com.coffeeshop.backend;

import com.coffeeshop.backend.service.EmailSender;
import com.coffeeshop.backend.service.MailjetEmailSender;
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
        "spring.datasource.url=jdbc:h2:mem:mailjet_sender_context_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "mocmien.email.mailjet.enabled=true",
        "mocmien.email.mailjet.api-key=test-key",
        "mocmien.email.mailjet.secret-key=test-secret",
        "mocmien.email.mailjet.sender-email=sender@example.test",
        "mocmien.email.mailjet.api-url=https://api.mailjet.com/v3.1/send",
        "mocmien.email.brevo.enabled=true",
        "mocmien.email.brevo.api-key=test-brevo-key",
        "mocmien.email.brevo.sender-email=brevo@example.test",
        "mocmien.email.enabled=true",
        "spring.mail.host=smtp.example.test",
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm",
        "jwt.expiration=3600000",
        "mocmien.security.otp-hmac-key=test-otp-hmac-key"
})
class MailjetEmailSenderContextTest {
    @Autowired ApplicationContext context;
    @Autowired EmailSender emailSender;

    @Test
    void mailjetHasPriorityAndExactlyOneSenderIsSelected() {
        assertEquals(1, Arrays.stream(context.getBeanNamesForType(EmailSender.class)).count());
        assertInstanceOf(MailjetEmailSender.class, emailSender);
    }
}
