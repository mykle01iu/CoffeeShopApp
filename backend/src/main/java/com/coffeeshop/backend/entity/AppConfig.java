package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name="app_config")
@Getter @Setter
public class AppConfig {
    public static final BigDecimal DEFAULT_SHIPPING_FEE = new BigDecimal("15000.00");
    public static final BigDecimal DEFAULT_FREE_SHIPPING_THRESHOLD = new BigDecimal("99000.00");
    @Id private Integer id=1;
    @Column(name="store_name") private String storeName;
    private String hotline;
    private String email;
    private String website;
    private String facebook;
    private String address;
    @Column(name="opening_hours",length=200) private String openingHours;
    @DecimalMin("0") @Digits(integer=13,fraction=2)
    @Column(name="shipping_fee",precision=15,scale=2) private BigDecimal shippingFee=DEFAULT_SHIPPING_FEE;
    @DecimalMin("0") @Digits(integer=13,fraction=2)
    @Column(name="free_shipping_threshold",precision=15,scale=2) private BigDecimal freeShippingThreshold=DEFAULT_FREE_SHIPPING_THRESHOLD;
    @Column(name="loyalty_policy",columnDefinition="TEXT") private String loyaltyPolicy;
    @Column(name="minimum_app_version",length=30) private String minimumAppVersion;
    @Column(name="maintenance_message",columnDefinition="TEXT") private String maintenanceMessage;
    @Column(name="updated_at") private LocalDateTime updatedAt=VietnamTime.now();
    @PreUpdate @PrePersist void touch(){updatedAt=VietnamTime.now();if(shippingFee==null)shippingFee=DEFAULT_SHIPPING_FEE;if(freeShippingThreshold==null)freeShippingThreshold=DEFAULT_FREE_SHIPPING_THRESHOLD;}
}
