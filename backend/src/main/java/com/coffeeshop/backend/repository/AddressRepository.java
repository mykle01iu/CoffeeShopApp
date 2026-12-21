package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findAllByUser_IdOrderByIsDefaultDescIdDesc(Long userId);
    Optional<Address> findByIdAndUser_Id(Long id, Long userId);
    long countByUser_Id(Long userId);
    Optional<Address> findByUser_IdAndIsDefaultTrue(Long userId);
    @Transactional
    void deleteAllByUser_Id(Long userId);
}
