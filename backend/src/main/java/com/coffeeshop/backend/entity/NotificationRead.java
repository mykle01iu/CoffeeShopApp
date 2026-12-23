package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter; import lombok.NoArgsConstructor; import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name="notification_reads", uniqueConstraints=@UniqueConstraint(columnNames={"notification_id","user_id"}))
@Getter @Setter @NoArgsConstructor
public class NotificationRead {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="notification_id") private Notification notification;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id") private User user;
    @Column(name="read_at",nullable=false) private LocalDateTime readAt=VietnamTime.now();
}
