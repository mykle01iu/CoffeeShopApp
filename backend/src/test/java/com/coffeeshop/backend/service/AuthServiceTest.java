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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;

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
    void adminCanStillLoginByEmail() {
        LoginRequest request = loginRequest("admin@example.com", "secret123");
        User admin = User.builder().id(1L).email("admin@example.com")
                .password("encoded-password").role(Role.ADMIN).build();
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("secret123", "encoded-password")).thenReturn(true);

        User authenticated = authService.login(request);
        assertSame(admin, authenticated);
        assertEquals(Role.ADMIN, authenticated.getRole());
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

    @Test
    void registerAcceptsPhoneAndAlwaysAssignsUserRole() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Nguyen Van A");
        request.setEmail("CUSTOMER@example.com");
        request.setPhone("+84912345678");
        request.setPassword("ExamplePassword123");
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(userRepository.existsByPhone("0912345678")).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        User user = authService.register(request);

        assertEquals("0912345678", user.getPhone());
        assertEquals("customer@example.com", user.getEmail());
        assertEquals("bcrypt-hash", user.getPassword());
        assertEquals(Role.USER, user.getRole());
    }

    @Test
    void legacyRegistrationAllowsMissingPhone() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Legacy User");
        request.setEmail("legacy@example.com");
        request.setPassword("secret123");
        when(userRepository.existsByEmail("legacy@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        assertEquals(null, authService.register(request).getPhone());
    }

    @Test
    void duplicatePhoneIsRejectedAfterNormalization() {
        RegisterRequest request = new RegisterRequest();
        request.setName("A"); request.setEmail("a@example.com");
        request.setPhone("+84912345678"); request.setPassword("secret123");
        when(userRepository.existsByEmail("a@example.com")).thenReturn(false);
        when(userRepository.existsByPhone("0912345678")).thenReturn(true);

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> authService.register(request)).getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void invalidPhoneIsRejected() {
        RegisterRequest request = new RegisterRequest();
        request.setName("A"); request.setEmail("a@example.com");
        request.setPhone("123"); request.setPassword("secret123");
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> authService.register(request)).getStatusCode());
    }

    @Test
    void loginByInternationalPhoneFindsSameAccount() {
        LoginRequest request = new LoginRequest();
        request.setIdentifier("+84912345678"); request.setPassword("secret123");
        User user = user("person@example.com", "encoded-password");
        when(userRepository.findByPhone("0912345678")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "encoded-password")).thenReturn(true);
        assertSame(user, authService.login(request));
    }

    @Test
    void nonExistentPhoneAndBadPasswordAreUnauthorized() {
        LoginRequest missing = new LoginRequest(); missing.setIdentifier("0912345678"); missing.setPassword("x");
        when(userRepository.findByPhone("0912345678")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.UNAUTHORIZED,
                assertThrows(ResponseStatusException.class, () -> authService.login(missing)).getStatusCode());

        LoginRequest wrongPassword = loginRequest("person@example.com", "wrong-password");
        User user = user("person@example.com", "encoded-password");
        when(userRepository.findByEmail("person@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);
        assertEquals(HttpStatus.UNAUTHORIZED,
                assertThrows(ResponseStatusException.class, () -> authService.login(wrongPassword)).getStatusCode());
    }

    @Test
    void conflictingEmailAndIdentifierAreRejected() {
        LoginRequest request = loginRequest("other@example.com", "secret123");
        request.setIdentifier("person@example.com");
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> authService.login(request)).getStatusCode());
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
