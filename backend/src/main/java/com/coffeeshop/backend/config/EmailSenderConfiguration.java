package com.coffeeshop.backend.config;

import com.coffeeshop.backend.service.DisabledEmailSender;
import com.coffeeshop.backend.service.EmailSender;
import com.coffeeshop.backend.service.MockEmailSender;
import com.coffeeshop.backend.service.SmtpEmailSender;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
public class EmailSenderConfiguration {

    @Bean
    @ConditionalOnExpression("${mocmien.email.enabled:false} && '${spring.mail.host:}' != '' && '${spring.mail.host:}' != 'localhost'")
    public EmailSender smtpEmailSender(JavaMailSender mailSender) {
        return new SmtpEmailSender(mailSender);
    }

    @Bean
    @Profile("!prod")
    @ConditionalOnProperty(name = "mocmien.email.sender", havingValue = "mock")
    @ConditionalOnExpression("${mocmien.email.enabled:false} == false")
    public MockEmailSender mockEmailSender() {
        return new MockEmailSender();
    }

    @Bean
    @ConditionalOnExpression("!(${mocmien.email.enabled:false} && '${spring.mail.host:}' != '' && '${spring.mail.host:}' != 'localhost') && ('${mocmien.email.sender:}' != 'mock' || environment.acceptsProfiles('prod'))")
    public EmailSender disabledEmailSender() {
        return new DisabledEmailSender();
    }
}
