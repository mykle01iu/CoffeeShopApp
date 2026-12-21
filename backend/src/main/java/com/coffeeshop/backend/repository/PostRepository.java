package com.coffeeshop.backend.repository;
import com.coffeeshop.backend.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.Optional;
public interface PostRepository extends JpaRepository<Post,Long> {
    Optional<Post> findBySlug(String slug);
    Page<Post> findByAvailableTrueAndPublishedAtLessThanEqualAndType(LocalDateTime now,String type,Pageable pageable);
    Page<Post> findByAvailableTrueAndPublishedAtLessThanEqual(LocalDateTime now,Pageable pageable);
}
