package com.coffeeshop.backend.repository;
import com.coffeeshop.backend.entity.UserDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface UserDeviceRepository extends JpaRepository<UserDevice,Long> {
    Optional<UserDevice> findByUser_IdAndFcmToken(Long userId,String fcmToken);
    List<UserDevice> findByUser_Id(Long userId);
}
