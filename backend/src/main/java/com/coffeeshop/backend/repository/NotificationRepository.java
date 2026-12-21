package com.coffeeshop.backend.repository;
import com.coffeeshop.backend.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface NotificationRepository extends JpaRepository<Notification,Long> {
    @Query("select n from Notification n where n.user.id=:userId or (n.user is null and (n.audienceTier is null or upper(n.audienceTier)=upper(:tier))) order by n.createdAt desc")
    Page<Notification> findForUser(@Param("userId")Long userId,@Param("tier")String tier, Pageable pageable);
    @Query("select count(n) from Notification n where n.user.id=:userId or (n.user is null and (n.audienceTier is null or upper(n.audienceTier)=upper(:tier)))")
    long countForUser(@Param("userId")Long userId,@Param("tier")String tier);
    boolean existsByEventKey(String eventKey);
}
