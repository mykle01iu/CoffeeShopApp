package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public class ContentDtos {
    public record BannerRequest(@NotBlank @Size(max=150) String title,@NotBlank @Size(max=500) String imageUrl,
                                @Size(max=30) String linkType,@Size(max=500) String linkTarget,
                                LocalDateTime startAt,LocalDateTime endAt,Integer sortOrder,Boolean available){}
    public record PopupRequest(@NotBlank @Size(max=150) String title,@NotBlank @Size(max=500) String imageUrl,
                               @Size(max=5000) String description,@Size(max=50) String buttonText,
                               @Size(max=30) String linkType,@Size(max=500) String linkTarget,
                               LocalDateTime startAt,LocalDateTime endAt,Integer priority,String displayFrequency,Boolean available){}
    public record PostRequest(@NotBlank @Size(max=200) String slug,@NotBlank @Size(max=200) String title,
                              @Size(max=500) String summary,@NotBlank String content,@Size(max=500) String imageUrl,
                              @NotBlank @Pattern(regexp="NEWS|EVENT|PROMOTION") String type,
                              LocalDateTime publishedAt,Boolean available){}
}
