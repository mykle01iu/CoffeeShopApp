package com.coffeeshop.backend.repository;
import com.coffeeshop.backend.entity.StaticPage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface StaticPageRepository extends JpaRepository<StaticPage,Long> {
    Optional<StaticPage> findBySlugIgnoreCaseAndAvailableTrue(String slug);
}
