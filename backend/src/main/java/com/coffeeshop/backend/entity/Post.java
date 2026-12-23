package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter; import lombok.NoArgsConstructor; import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name="posts")
@Getter @Setter @NoArgsConstructor
public class Post {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=200,unique=true) private String slug;
    @Column(nullable=false,length=200) private String title;
    @Column(length=500) private String summary;
    @Column(nullable=false,columnDefinition="TEXT") private String content;
    @Column(name="image_url",length=500) private String imageUrl;
    @Column(nullable=false,length=20) private String type;
    @Column(name="published_at") private LocalDateTime publishedAt;
    @Column(nullable=false) private Boolean available=true;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
    @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt;
    @PrePersist void prePersist(){createdAt=VietnamTime.now();updatedAt=createdAt;if(available==null)available=true;}
    @PreUpdate void preUpdate(){updatedAt=VietnamTime.now();}
}
