package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name="pages")
@Getter @Setter
public class StaticPage {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,unique=true,length=200) private String slug;
    @Column(nullable=false,length=200) private String title;
    @Column(nullable=false,columnDefinition="TEXT") private String content;
    @Column(nullable=false) private Boolean available=true;
    @Column(name="review_confirmed",nullable=false) private Boolean reviewConfirmed=false;
    @Column(name="created_at") private LocalDateTime createdAt=VietnamTime.now();
    @Column(name="updated_at") private LocalDateTime updatedAt=VietnamTime.now();
    @PreUpdate @PrePersist void touch(){updatedAt=VietnamTime.now();if(available==null)available=true;if(reviewConfirmed==null)reviewConfirmed=false;}
}
