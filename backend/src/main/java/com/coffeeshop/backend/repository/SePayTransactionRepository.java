package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.SePayTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SePayTransactionRepository extends JpaRepository<SePayTransaction, Long> { }
