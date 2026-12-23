package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter; import lombok.NoArgsConstructor; import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name="popups")
@Getter @Setter @NoArgsConstructor
public class Popup {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=150) private String title;
    @Column(name="image_url",nullable=false,length=500) private String imageUrl;
    @Column(columnDefinition="TEXT") private String description;
    @Column(name="button_text",length=50) private String buttonText;
    @Column(name="link_type",length=30) private String linkType;
    @Column(name="link_target",length=500) private String linkTarget;
    @Column(name="start_at") private LocalDateTime startAt;
    @Column(name="end_at") private LocalDateTime endAt;
    @Column(nullable=false) private Integer priority=0;
    @Column(name="display_frequency",length=30) private String displayFrequency;
    @Column(nullable=false) private Boolean available=true;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
    @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt;
    @PrePersist void prePersist(){createdAt=VietnamTime.now();updatedAt=createdAt;if(available==null)available=true;if(priority==null)priority=0;}
    @PreUpdate void preUpdate(){updatedAt=VietnamTime.now();}
}
