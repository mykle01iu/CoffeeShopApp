package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.UpdateProfileRequest;
import com.coffeeshop.backend.entity.Role;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {
    @Mock UserRepository userRepository;
    @Mock Authentication authentication;
    @InjectMocks UserProfileService profileService;

    @Test void updateProfileSavesNormalizedPhoneForAuthenticatedAccount() {
        User user = user(1L, "0911111111");
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("owner@example.com");
        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(user));
        when(userRepository.findByPhone("0912345678")).thenReturn(Optional.empty());
        when(userRepository.save(user)).thenReturn(user);

        var response = profileService.updateMyProfile(authentication,
                new UpdateProfileRequest("Updated Name", "+84912345678"));

        assertEquals("0912345678", response.phone());
        assertEquals("Updated Name", user.getName());
    }

    @Test void updateProfileRejectsPhoneOwnedByAnotherAccount() {
        User user = user(1L, null);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("owner@example.com");
        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(user));
        when(userRepository.findByPhone("0912345678")).thenReturn(Optional.of(user(2L, "0912345678")));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> profileService.updateMyProfile(authentication,
                        new UpdateProfileRequest("Owner", "0912345678")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    private static User user(Long id, String phone) {
        return User.builder().id(id).name("Owner").email("owner@example.com")
                .phone(phone).password("hash").role(Role.USER).build();
    }
}
