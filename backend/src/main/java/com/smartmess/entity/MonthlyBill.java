package com.smartmess.entity;

import com.smartmess.entity.enums.BillStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "monthly_bills",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bill_customer_period",
            columnNames = {"customer_id", "billing_year", "billing_month"})
    },
    indexes = {
        @Index(name = "idx_bills_period", columnList = "billing_year, billing_month"),
        @Index(name = "idx_bills_status", columnList = "status")
    }
)
public class MonthlyBill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bill_number", nullable = false, unique = true, length = 30)
    private String billNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "billing_year", nullable = false)
    private Integer billingYear;

    @Column(name = "billing_month", nullable = false)
    private Integer billingMonth;

    @Column(name = "total_lunch_tiffins", nullable = false)
    private Integer totalLunchTiffins = 0;

    @Column(name = "total_dinner_tiffins", nullable = false)
    private Integer totalDinnerTiffins = 0;

    @Column(name = "total_tiffins", nullable = false)
    private Integer totalTiffins = 0;

    @Column(name = "price_per_tiffin_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerTiffinSnapshot;

    @Column(name = "gross_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal grossAmount = BigDecimal.ZERO;

    @Column(name = "advance_applied", nullable = false, precision = 12, scale = 2)
    private BigDecimal advanceApplied = BigDecimal.ZERO;

    @Column(name = "other_payments", nullable = false, precision = 12, scale = 2)
    private BigDecimal otherPayments = BigDecimal.ZERO;

    @Column(name = "amount_due", nullable = false, precision = 12, scale = 2)
    private BigDecimal amountDue = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillStatus status = BillStatus.DRAFT;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "approved_by", length = 50)
    private String approvedBy;

    @Column(name = "generated_at", nullable = false, updatable = false)
    private LocalDateTime generatedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "monthlyBill", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BillItem> items = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.generatedAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public void recalculateTotals() {
        this.totalTiffins = (totalLunchTiffins != null ? totalLunchTiffins : 0)
            + (totalDinnerTiffins != null ? totalDinnerTiffins : 0);
        this.grossAmount = pricePerTiffinSnapshot.multiply(BigDecimal.valueOf(this.totalTiffins));
        BigDecimal paidTotal = (advanceApplied != null ? advanceApplied : BigDecimal.ZERO)
            .add(otherPayments != null ? otherPayments : BigDecimal.ZERO);
        BigDecimal due = grossAmount.subtract(paidTotal);
        this.amountDue = due.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : due;

        if (this.status != BillStatus.DRAFT) {
            if (this.amountDue.compareTo(BigDecimal.ZERO) == 0) {
                this.status = BillStatus.PAID;
            } else if (paidTotal.compareTo(BigDecimal.ZERO) > 0) {
                this.status = BillStatus.PARTIALLY_PAID;
            } else {
                this.status = BillStatus.APPROVED;
            }
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBillNumber() { return billNumber; }
    public void setBillNumber(String billNumber) { this.billNumber = billNumber; }

    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }

    public Integer getBillingYear() { return billingYear; }
    public void setBillingYear(Integer billingYear) { this.billingYear = billingYear; }

    public Integer getBillingMonth() { return billingMonth; }
    public void setBillingMonth(Integer billingMonth) { this.billingMonth = billingMonth; }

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

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<BillItem> getItems() { return items; }
    public void setItems(List<BillItem> items) { this.items = items; }
}
