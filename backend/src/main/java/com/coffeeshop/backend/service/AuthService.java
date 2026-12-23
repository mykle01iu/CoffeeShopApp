package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.LoginRequest;
import com.coffeeshop.backend.dto.RegisterRequest;
import com.coffeeshop.backend.entity.Role;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.util.VietnamPhoneNumber;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Set;
import java.util.Locale;

@Service
public class AuthService {
    private static final String INVALID_CREDENTIALS = "Email/so dien thoai hoac mat khau khong dung";
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    @Autowired(required=false)
    private SecurityAuditService audit;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(RegisterRequest request) {
        if (request.getBirthday() != null && request.getBirthday().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Birthday cannot be in the future");
        }
        String gender = request.getGender() == null ? null : request.getGender().trim().toUpperCase(Locale.ROOT);
        if (gender != null && !Set.of("MALE", "FEMALE", "OTHER", "PREFER_NOT_TO_SAY").contains(gender)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Gender must be MALE, FEMALE, OTHER, or PREFER_NOT_TO_SAY");
        }
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String phone;
        try {
            phone = VietnamPhoneNumber.normalize(request.getPhone());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "So dien thoai Viet Nam khong hop le");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email da ton tai");
        }
        if (phone != null && userRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "So dien thoai da ton tai");
        }
        User user = User.builder()
                .name(request.getName().trim())
                .email(email)
                .phone(phone)
                .birthday(request.getBirthday())
                .gender(gender)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .build();
        try {
            return userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            // Pre-checks improve the response; database UNIQUE constraints win races.
            if (phone != null && userRepository.existsByPhone(phone)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "So dien thoai da ton tai");
            }
            if (userRepository.existsByEmail(email)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email da ton tai");
            }
            throw ex;
        }
    }

    public User login(LoginRequest request) {
        String supplied = request.getIdentifier() != null && !request.getIdentifier().isBlank()
                ? request.getIdentifier().trim() : request.getEmail().trim();
        String identifier = normalizeIdentifier(supplied);
        if (request.getIdentifier() != null && !request.getIdentifier().isBlank()
                && request.getEmail() != null && !request.getEmail().isBlank()
                && !identifier.equals(normalizeIdentifier(request.getEmail()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email va identifier khong khop");
        }
        User user = (identifier.startsWith("PHONE:")
                ? userRepository.findByPhone(identifier.substring(6))
                : userRepository.findByEmail(identifier.substring(6)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS));
        if (Boolean.FALSE.equals(user.getEnabled())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            if (audit != null) audit.record(user.getId(), "LOGIN_FAILED", "Invalid password");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }
        return user;
    }

    private String normalizeIdentifier(String value) {
        if (value.contains("@")) return "EMAIL:" + value.trim().toLowerCase(Locale.ROOT);
        try {
            return "PHONE:" + VietnamPhoneNumber.normalize(value);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }
    }
}
