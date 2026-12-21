package com.coffeeshop.backend.repository;
import com.coffeeshop.backend.entity.Popup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface PopupRepository extends JpaRepository<Popup,Long> {
    List<Popup> findByAvailableTrueOrderByPriorityDesc();
}
