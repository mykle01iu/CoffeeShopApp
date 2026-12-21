package com.coffeeshop.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "order_detail_toppings")
@Getter
@Setter
@NoArgsConstructor
public class OrderDetailTopping {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_detail_id", nullable = false)
    private OrderDetail orderDetail;

    @Column(name = "topping_id")
    private Long toppingId;

    @Column(name = "topping_name", nullable = false, length = 100)
    private String toppingName;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice;

    public OrderDetailTopping(Long toppingId, String toppingName, BigDecimal unitPrice) {
        this.toppingId = toppingId;
        this.toppingName = toppingName;
        this.unitPrice = unitPrice;
    }
}
