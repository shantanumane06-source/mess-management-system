package com.smartmess.entity;

import com.smartmess.entity.enums.MealSession;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "bill_items", indexes = {
    @Index(name = "idx_bill_items_bill", columnList = "monthly_bill_id")
})
public class BillItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monthly_bill_id", nullable = false)
    private MonthlyBill monthlyBill;

    @Column(name = "item_description", nullable = false, length = 150)
    private String itemDescription;

    @Enumerated(EnumType.STRING)
    @Column(name = "meal_session", nullable = false, length = 15)
    private MealSession mealSession;

    @Column(nullable = false)
    private Integer quantity = 0;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal = BigDecimal.ZERO;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MonthlyBill getMonthlyBill() { return monthlyBill; }
    public void setMonthlyBill(MonthlyBill monthlyBill) { this.monthlyBill = monthlyBill; }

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
