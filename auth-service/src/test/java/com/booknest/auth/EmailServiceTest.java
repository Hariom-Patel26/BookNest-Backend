package com.booknest.auth;

import com.booknest.auth.service.EmailService;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock JavaMailSender mailSender;
    @Mock MimeMessage mimeMessage;

    @InjectMocks EmailService emailService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "fromEmail", "noreply@booknest.local");
        ReflectionTestUtils.setField(emailService, "fromName", "BookNest");
        ReflectionTestUtils.setField(emailService, "expiryMinutes", 10);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "John Doe, 123456",
        ", 654321",
        "'  ', 654321"
    })
    void sendOtpEmail_variousNames(String name, String otp) {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        emailService.sendOtpEmail("user@example.com", name, otp);
        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void sendOtpEmail_mailSendFailure_swallowsException() {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailSendException("SMTP error"))
            .when(mailSender).send(any(MimeMessage.class));

        // Should NOT throw — failures are swallowed per design
        org.assertj.core.api.Assertions.assertThatCode(() -> 
            emailService.sendOtpEmail("user@example.com", "Test", "111111")
        ).doesNotThrowAnyException();
    }

    @Test
    void sendOtpEmail_runtimeException_swallowsException() {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new RuntimeException("Connection refused"))
            .when(mailSender).send(any(MimeMessage.class));

        // Should NOT throw
        org.assertj.core.api.Assertions.assertThatCode(() -> 
            emailService.sendOtpEmail("user@example.com", "Test", "222222")
        ).doesNotThrowAnyException();
    }
}
