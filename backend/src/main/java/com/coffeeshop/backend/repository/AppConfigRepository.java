package com.coffeeshop.backend.repository;
import com.coffeeshop.backend.entity.AppConfig;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AppConfigRepository extends JpaRepository<AppConfig,Integer> {}
