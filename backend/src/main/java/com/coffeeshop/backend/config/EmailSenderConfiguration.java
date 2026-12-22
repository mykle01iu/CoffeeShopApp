package com.coffeeshop.backend.config;

import com.coffeeshop.backend.service.DisabledEmailSender;
import com.coffeeshop.backend.service.BrevoEmailSender;
import com.coffeeshop.backend.service.EmailSender;
import com.coffeeshop.backend.service.MailjetEmailSender;
import com.coffeeshop.backend.service.MockEmailSender;
import com.coffeeshop.backend.service.SmtpEmailSender;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSender;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class EmailSenderConfiguration {

    @Bean
    @ConditionalOnExpression("${mocmien.email.mailjet.enabled:false} && '${mocmien.email.mailjet.api-key:}' != '' && '${mocmien.email.mailjet.secret-key:}' != '' && '${mocmien.email.mailjet.sender-email:}' != ''")
    public EmailSender mailjetEmailSender(JsonMapper objectMapper,
                                          @Value("${mocmien.email.mailjet.api-key}") String apiKey,
                                          @Value("${mocmien.email.mailjet.secret-key}") String secretKey,
                                          @Value("${mocmien.email.mailjet.sender-email}") String senderEmail,
                                          @Value("${mocmien.email.mailjet.sender-name:Mộc Miên Coffee}") String senderName,
                                          @Value("${mocmien.email.mailjet.api-url:https://api.mailjet.com/v3.1/send}") String apiUrl,
                                          @Value("${mocmien.email.mailjet.timeout-seconds:10}") int timeoutSeconds,
                                          @Value("${mocmien.security.otp-expiration-minutes:5}") int otpExpirationMinutes) {
        Duration timeout = Duration.ofSeconds(timeoutSeconds);
        HttpClient client = HttpClient.newBuilder().connectTimeout(timeout).build();
        return new MailjetEmailSender(client, objectMapper, apiKey, secretKey, senderEmail,
                senderName, apiUrl, timeout, otpExpirationMinutes);
    }

    @Bean
    @ConditionalOnExpression("${mocmien.email.mailjet.enabled:false} == false && ${mocmien.email.brevo.enabled:false} && '${mocmien.email.brevo.api-key:}' != '' && '${mocmien.email.brevo.sender-email:}' != ''")
    public EmailSender brevoEmailSender(JsonMapper objectMapper,
                                        @Value("${mocmien.email.brevo.api-key}") String apiKey,
                                        @Value("${mocmien.email.brevo.sender-email}") String senderEmail,
                                        @Value("${mocmien.email.brevo.sender-name:Mộc Miên Coffee}") String senderName,
                                        @Value("${mocmien.email.brevo.api-url:https://api.brevo.com/v3/smtp/email}") String apiUrl,
                                        @Value("${mocmien.email.brevo.timeout-seconds:10}") int timeoutSeconds,
                                        @Value("${mocmien.security.otp-expiration-minutes:5}") int otpExpirationMinutes) {
        Duration timeout = Duration.ofSeconds(timeoutSeconds);
        HttpClient client = HttpClient.newBuilder().connectTimeout(timeout).build();
        return new BrevoEmailSender(client, objectMapper, apiKey, senderEmail, senderName, apiUrl, timeout, otpExpirationMinutes);
    }

    @Bean
    @ConditionalOnExpression("${mocmien.email.mailjet.enabled:false} == false && ${mocmien.email.enabled:false} && !${mocmien.email.brevo.enabled:false} && '${spring.mail.host:}' != '' && '${spring.mail.host:}' != 'localhost'")
    public EmailSender smtpEmailSender(JavaMailSender mailSender,
                                       @Value("${mocmien.security.otp-expiration-minutes:5}") int otpExpirationMinutes) {
        return new SmtpEmailSender(mailSender);
    }

    @Bean
    @Profile("!prod")
    @ConditionalOnProperty(name = "mocmien.email.sender", havingValue = "mock")
    @ConditionalOnExpression("${mocmien.email.mailjet.enabled:false} == false && ${mocmien.email.enabled:false} == false && ${mocmien.email.brevo.enabled:false} == false")
    public MockEmailSender mockEmailSender() {
        return new MockEmailSender();
    }

    @Bean
    @ConditionalOnMissingBean(EmailSender.class)
    public EmailSender disabledEmailSender() {
        return new DisabledEmailSender();
    }
}
