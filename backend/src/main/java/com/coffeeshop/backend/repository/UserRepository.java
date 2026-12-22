package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.time.LocalDateTime;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)")
    Optional<User> findByEmailForOtpUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.phone = :phone")
    Optional<User> findByPhoneForOtpUpdate(@Param("phone") String phone);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByMemberCode(String memberCode);

    long countByRole(Role role);

    long countByCreatedAtAfter(LocalDateTime createdAt);
    long countByTierIgnoreCase(String tier);

    Optional<User> findByMemberCodeIgnoreCase(String memberCode);
    java.util.List<User> findByTierIgnoreCase(String tier);

    @Query("SELECT u FROM User u WHERE "
            + "(:search IS NULL OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(u.phone, '')) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(u.memberCode) LIKE LOWER(CONCAT('%', :search, '%'))) AND "
            + "(:tier IS NULL OR UPPER(u.tier) = UPPER(:tier))")
    Page<User> searchMembers(@Param("search") String search, @Param("tier") String tier, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForAddressUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForOrderUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForOtpUpdate(@Param("id") Long id);

    @Query("SELECT u FROM User u WHERE "
            + "(:search IS NULL OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))) AND "
            + "(:role IS NULL OR u.role = :role)")
    Page<User> searchUsers(@Param("search") String search,
                           @Param("role") Role role,
                           Pageable pageable);
}
