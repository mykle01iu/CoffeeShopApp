package com.coffeeshop.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "product_toppings", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"product_id", "topping_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductTopping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topping_id", nullable = false)
    private Topping topping;
}
