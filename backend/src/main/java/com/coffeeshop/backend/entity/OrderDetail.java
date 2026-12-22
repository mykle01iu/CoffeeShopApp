package com.coffeeshop.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "order_details")
@Getter
@Setter
@NoArgsConstructor
public class OrderDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(length = 10)
    private String size;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "sugar_level")
    private Integer sugarLevel;

    @Column(name = "ice_level", length = 20)
    private String iceLevel;

    @Column(length = 20)
    private String temperature;

    @Column(name = "warm_up", nullable = false)
    private Boolean warmUp = false;

    @Column(name = "topping_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal toppingPrice = BigDecimal.ZERO;

    @Column(length = 1000)
    private String note;

    @Column(name = "line_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal lineTotal;

    @OneToMany(mappedBy = "orderDetail", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<OrderDetailTopping> toppings = new LinkedHashSet<>();

    public OrderDetail(Long productId, String productName, BigDecimal unitPrice, Integer quantity) {
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.toppingPrice = BigDecimal.ZERO;
        this.warmUp = false;
        this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public void addTopping(OrderDetailTopping topping) {
        topping.setOrderDetail(this);
        toppings.add(topping);
    }
}
