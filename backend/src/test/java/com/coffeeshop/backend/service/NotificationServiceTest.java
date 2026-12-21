package com.coffeeshop.backend.service;

import com.coffeeshop.backend.entity.Notification;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.NotificationReadRepository;
import com.coffeeshop.backend.repository.NotificationRepository;
import com.coffeeshop.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    @Test
    void duplicateEventKeyCreatesOnlyOneNotification() {
        NotificationRepository notifications=mock(NotificationRepository.class);
        NotificationReadRepository reads=mock(NotificationReadRepository.class);
        UserRepository users=mock(UserRepository.class);
        when(notifications.existsByEventKey("ORDER:1:PENDING")).thenReturn(false,true);
        when(notifications.saveAndFlush(any(Notification.class))).thenAnswer(i->i.getArgument(0));
        NotificationService service=new NotificationService(notifications,reads,users);
        User user=new User();user.setId(1L);

        assertNotNull(service.create(user,"pending","body","ORDER","ORDER","1","ORDER:1:PENDING"));
        assertTrue(notifications.existsByEventKey("ORDER:1:PENDING"));
        verify(notifications,times(1)).saveAndFlush(any(Notification.class));
    }

    @Test
    void existingEventKeyIsNotCreatedAgain() {
        NotificationRepository notifications=mock(NotificationRepository.class);
        when(notifications.existsByEventKey("ORDER:1:CONFIRMED")).thenReturn(true);
        NotificationService service=new NotificationService(notifications,mock(NotificationReadRepository.class),mock(UserRepository.class));

        assertNull(service.create(new User(),"confirmed","body","ORDER","ORDER","1","ORDER:1:CONFIRMED"));
        verify(notifications,never()).saveAndFlush(any(Notification.class));
    }
}
