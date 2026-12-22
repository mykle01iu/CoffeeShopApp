package com.coffeeshop.backend;

import com.coffeeshop.backend.service.BrevoEmailSender;
import com.coffeeshop.backend.service.EmailSender;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.InetSocketAddress;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@ActiveProfiles("prod")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:brevo_sender_context_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "mocmien.email.enabled=true",
        "mocmien.email.brevo.enabled=true",
        "mocmien.email.brevo.api-key=test-api-key",
        "mocmien.email.brevo.sender-email=sender@example.test",
        "mocmien.email.brevo.sender-name=Mộc Miên Coffee",
        "spring.mail.host=smtp.example.test",
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm",
        "jwt.expiration=3600000",
        "mocmien.security.otp-hmac-key=test-otp-hmac-key"
})
class BrevoEmailSenderContextTest {
    private static final HttpServer SERVER;
    static {
        try {
            SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (Exception ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("mocmien.email.brevo.api-url",
                () -> "http://127.0.0.1:" + SERVER.getAddress().getPort() + "/v3/smtp/email");
    }

    @Autowired ApplicationContext context;
    @Autowired EmailSender emailSender;

    @Test
    void brevoHasPriorityAndExactlyOneSenderIsSelected() {
        assertEquals(1, Arrays.stream(context.getBeanNamesForType(EmailSender.class)).count());
        assertInstanceOf(BrevoEmailSender.class, emailSender);
    }
}
