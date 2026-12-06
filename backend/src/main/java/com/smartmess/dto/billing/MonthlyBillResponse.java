package com.smartmess.dto.billing;

import com.smartmess.entity.enums.BillStatus;
import com.smartmess.entity.enums.MealSession;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class MonthlyBillResponse {
    private Long id;
    private String billNumber;
    private Long customerId;
    private String customerCode;
    private String customerName;
    private String fullMobile;
    private BigDecimal customerAdvanceBalance;
    private Integer billingYear;
    private Integer billingMonth;
    private String billingPeriodLabel;
    private Integer totalLunchTiffins;
    private Integer totalDinnerTiffins;
    private Integer totalTiffins;
    private BigDecimal pricePerTiffinSnapshot;
    private BigDecimal grossAmount;
    private BigDecimal advanceApplied;
    private BigDecimal otherPayments;
    private BigDecimal amountDue;
    private BillStatus status;
    private LocalDateTime approvedAt;
    private String approvedBy;
    private LocalDateTime generatedAt;
    private String whatsappStatus;
    private List<ItemDto> items;

    public static class ItemDto {
        private Long id;
        private String itemDescription;
        private MealSession mealSession;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getItemDescription() { return itemDescription; }
        public void setItemDescription(String itemDescription) { this.itemDescription = itemDescription; }
        public MealSession getMealSession() { return mealSession; }
        public void setMealSession(MealSession mealSession) { this.mealSession = mealSession; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
        public BigDecimal getLineTotal() { return lineTotal; }
        public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBillNumber() { return billNumber; }
    public void setBillNumber(String billNumber) { this.billNumber = billNumber; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getCustomerCode() { return customerCode; }
    public void setCustomerCode(String customerCode) { this.customerCode = customerCode; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getFullMobile() { return fullMobile; }
    public void setFullMobile(String fullMobile) { this.fullMobile = fullMobile; }

    public BigDecimal getCustomerAdvanceBalance() { return customerAdvanceBalance; }
    public void setCustomerAdvanceBalance(BigDecimal customerAdvanceBalance) { this.customerAdvanceBalance = customerAdvanceBalance; }

    public Integer getBillingYear() { return billingYear; }
    public void setBillingYear(Integer billingYear) { this.billingYear = billingYear; }

    public Integer getBillingMonth() { return billingMonth; }
    public void setBillingMonth(Integer billingMonth) { this.billingMonth = billingMonth; }

    public String getBillingPeriodLabel() { return billingPeriodLabel; }
    public void setBillingPeriodLabel(String billingPeriodLabel) { this.billingPeriodLabel = billingPeriodLabel; }

    public Integer getTotalLunchTiffins() { return totalLunchTiffins; }
    public void setTotalLunchTiffins(Integer totalLunchTiffins) { this.totalLunchTiffins = totalLunchTiffins; }

    public Integer getTotalDinnerTiffins() { return totalDinnerTiffins; }
    public void setTotalDinnerTiffins(Integer totalDinnerTiffins) { this.totalDinnerTiffins = totalDinnerTiffins; }

    public Integer getTotalTiffins() { return totalTiffins; }
    public void setTotalTiffins(Integer totalTiffins) { this.totalTiffins = totalTiffins; }

    public BigDecimal getPricePerTiffinSnapshot() { return pricePerTiffinSnapshot; }
    public void setPricePerTiffinSnapshot(BigDecimal pricePerTiffinSnapshot) { this.pricePerTiffinSnapshot = pricePerTiffinSnapshot; }

    public BigDecimal getGrossAmount() { return grossAmount; }
    public void setGrossAmount(BigDecimal grossAmount) { this.grossAmount = grossAmount; }

    public BigDecimal getAdvanceApplied() { return advanceApplied; }
    public void setAdvanceApplied(BigDecimal advanceApplied) { this.advanceApplied = advanceApplied; }

    public BigDecimal getOtherPayments() { return otherPayments; }
    public void setOtherPayments(BigDecimal otherPayments) { this.otherPayments = otherPayments; }

    public BigDecimal getAmountDue() { return amountDue; }
    public void setAmountDue(BigDecimal amountDue) { this.amountDue = amountDue; }

    public BillStatus getStatus() { return status; }
    public void setStatus(BillStatus status) { this.status = status; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }

    public String getWhatsappStatus() { return whatsappStatus; }
    public void setWhatsappStatus(String whatsappStatus) { this.whatsappStatus = whatsappStatus; }

    public List<ItemDto> getItems() { return items; }
    public void setItems(List<ItemDto> items) { this.items = items; }
}
