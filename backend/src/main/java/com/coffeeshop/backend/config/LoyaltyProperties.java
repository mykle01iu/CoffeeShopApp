package com.coffeeshop.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "mocmien.loyalty")
public class LoyaltyProperties {
    private BigDecimal spendPerBean = new BigDecimal("10000.00");
    private BigDecimal voucherValueVnd = new BigDecimal("1000.00");
    private long reviewRewardBeans = 2;
    public BigDecimal getSpendPerBean() { return spendPerBean; }
    public void setSpendPerBean(BigDecimal spendPerBean) { this.spendPerBean = spendPerBean; }
    public BigDecimal getVoucherValueVnd() { return voucherValueVnd; }
    public void setVoucherValueVnd(BigDecimal voucherValueVnd) { this.voucherValueVnd = voucherValueVnd; }
    public long getReviewRewardBeans() { return reviewRewardBeans; }
    public void setReviewRewardBeans(long reviewRewardBeans) { this.reviewRewardBeans = reviewRewardBeans; }
}
