package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter; import lombok.NoArgsConstructor; import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name="notifications")
@Getter @Setter @NoArgsConstructor
public class Notification {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id") private User user;
    @Column(nullable=false,length=150) private String title;
    @Column(nullable=false,length=1000) private String body;
    @Column(nullable=false,length=30) private String type;
    @Column(name="reference_type",length=30) private String referenceType;
    @Column(name="reference_id",length=100) private String referenceId;
    @Column(name="event_key",length=150,unique=true) private String eventKey;
    @Column(name="audience_tier",length=30) private String audienceTier;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt=VietnamTime.now();
}
