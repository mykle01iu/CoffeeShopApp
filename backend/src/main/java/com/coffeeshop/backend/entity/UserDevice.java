package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter; import lombok.NoArgsConstructor; import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name="user_devices")
@Getter @Setter @NoArgsConstructor
public class UserDevice {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id") private User user;
    @Column(name="fcm_token",nullable=false,length=500) private String fcmToken;
    @Column(nullable=false,length=20) private String platform;
    @Column(nullable=false) private Boolean active=true;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
    @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt;
    @PrePersist void prePersist(){createdAt=VietnamTime.now();updatedAt=createdAt;if(active==null)active=true;}
    @PreUpdate void preUpdate(){updatedAt=VietnamTime.now();}
}
