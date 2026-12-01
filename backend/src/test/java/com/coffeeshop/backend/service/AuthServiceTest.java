package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.LoginRequest;
import com.coffeeshop.backend.dto.RegisterRequest;
import com.coffeeshop.backend.entity.Role;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginReturnsUserWhenCredentialsAreValid() {
        LoginRequest request = loginRequest("person@example.com", "secret123");
        User user = user("person@example.com", "encoded-password");
        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.getPassword(), user.getPassword())).thenReturn(true);

        assertSame(user, authService.login(request));
    }

    @Test
    void loginReturnsUnauthorizedWhenPasswordIsWrong() {
        LoginRequest request = loginRequest("person@example.com", "wrong-password");
        User user = user("person@example.com", "encoded-password");
        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.getPassword(), user.getPassword())).thenReturn(false);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    @Test
    void loginPropagatesRepositorySystemFailure() {
        LoginRequest request = loginRequest("person@example.com", "secret123");
        IllegalStateException databaseFailure = new IllegalStateException("database unavailable");
        when(userRepository.findByEmail(request.getEmail())).thenThrow(databaseFailure);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> authService.login(request));

        assertSame(databaseFailure, thrown);
    }

    @Test
    void duplicateRegistrationRemainsBadRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("person@example.com");
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.register(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    private static LoginRequest loginRequest(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    private static User user(String email, String password) {
        return User.builder()
                .id(10L)
                .name("Test User")
                .email(email)
                .password(password)
                .role(Role.USER)
                .build();
    }
}
