package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "phone", unique = true, length = 16)
    private String phone;

    @Column
    private LocalDate birthday;

    @Column(length = 30)
    private String gender;

    @Column(length = 500)
    private String avatarUrl;

    @Column(name = "member_code", nullable = false, unique = true, length = 32)
    private String memberCode;

    @Column(nullable = false, length = 30)
    private String tier;

    @Column(name = "tier_since", nullable = false)
    private LocalDateTime tierSince;

    @Column(name = "bean_balance", nullable = false)
    private Long beanBalance;

    @Column(name = "tier_qualifying_beans", nullable = false)
    private Long tierQualifyingBeans;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(name = "security_version", nullable = false)
    private Integer securityVersion = 0;

    @Column(name = "password_changed_at")
    private LocalDateTime passwordChangedAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = VietnamTime.now();
        }

        if (role == null) {
            role = Role.USER;
        }
        if (memberCode == null) {
            memberCode = "MM" + UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 12).toUpperCase(java.util.Locale.ROOT);
        }
        if (tier == null) tier = "SEED";
        if (tierSince == null) tierSince = createdAt;
        if (beanBalance == null) beanBalance = 0L;
        if (tierQualifyingBeans == null) tierQualifyingBeans = 0L;
        if (enabled == null) enabled = true;
        if (securityVersion == null) securityVersion = 0;
    }
}
