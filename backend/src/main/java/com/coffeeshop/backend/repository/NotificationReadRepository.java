package com.coffeeshop.backend.repository;
import com.coffeeshop.backend.entity.NotificationRead;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface NotificationReadRepository extends JpaRepository<NotificationRead,Long> {
    Optional<NotificationRead> findByNotification_IdAndUser_Id(Long notificationId,Long userId);
    long countByUser_Id(Long userId);
}
