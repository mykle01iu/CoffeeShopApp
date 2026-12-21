package com.coffeeshop.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "mocmien.payment.vietqr")
public class VietQrProperties {
    private String bankId = "";
    private String accountNo = "";
    private String template = "compact2";
    private String accountName = "";

    public String getBankId() { return bankId; }
    public void setBankId(String bankId) { this.bankId = bankId; }
    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }
    public String getTemplate() { return template; }
    public void setTemplate(String template) { this.template = template; }
    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }
}
