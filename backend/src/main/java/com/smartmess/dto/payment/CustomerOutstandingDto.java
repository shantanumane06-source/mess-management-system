package com.smartmess.dto.payment;

import java.math.BigDecimal;

public class CustomerOutstandingDto {
    private Long customerId;
    private String customerCode;
    private String customerName;
    private String fullMobile;
    private BigDecimal totalBilledDue;
    private BigDecimal advanceBalance;
    private BigDecimal netPayable;

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getCustomerCode() { return customerCode; }
    public void setCustomerCode(String customerCode) { this.customerCode = customerCode; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getFullMobile() { return fullMobile; }
    public void setFullMobile(String fullMobile) { this.fullMobile = fullMobile; }

    public BigDecimal getTotalBilledDue() { return totalBilledDue; }
    public void setTotalBilledDue(BigDecimal totalBilledDue) { this.totalBilledDue = totalBilledDue; }

    public BigDecimal getAdvanceBalance() { return advanceBalance; }
    public void setAdvanceBalance(BigDecimal advanceBalance) { this.advanceBalance = advanceBalance; }

    public BigDecimal getNetPayable() { return netPayable; }
    public void setNetPayable(BigDecimal netPayable) { this.netPayable = netPayable; }
}
