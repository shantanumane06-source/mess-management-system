package com.smartmess.entity;

import com.smartmess.entity.enums.CustomerStatus;
import com.smartmess.entity.enums.Gender;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "customers", indexes = {
    @Index(name = "idx_customers_status", columnList = "status"),
    @Index(name = "idx_customers_name", columnList = "full_name"),
    @Index(name = "idx_customers_mobile", columnList = "mobile_number")
})
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_code", nullable = false, unique = true, length = 20)
    private String customerCode;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Gender gender;

    @Column(name = "country_code", nullable = false, length = 8)
    private String countryCode = "+91";

    @Column(name = "mobile_number", nullable = false, length = 15)
    private String mobileNumber;

    @Column(name = "full_mobile", nullable = false, unique = true, length = 25)
    private String fullMobile;

    @Column(name = "price_per_tiffin", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerTiffin;

    @Column(name = "advance_balance", nullable = false, precision = 12, scale = 2)
    private BigDecimal advanceBalance = BigDecimal.ZERO;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private CustomerStatus status = CustomerStatus.ACTIVE;

    @Column(length = 500)
    private String address;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        syncFullMobile();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        syncFullMobile();
    }

    public void syncFullMobile() {
        String cc = countryCode != null ? countryCode.trim() : "+91";
        if (!cc.startsWith("+")) {
            cc = "+" + cc;
        }
        this.countryCode = cc;
        String num = mobileNumber != null ? mobileNumber.replaceAll("\\s+", "") : "";
        this.mobileNumber = num;
        this.fullMobile = cc + num;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCustomerCode() { return customerCode; }
    public void setCustomerCode(String customerCode) { this.customerCode = customerCode; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }

    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public String getFullMobile() { return fullMobile; }
    public void setFullMobile(String fullMobile) { this.fullMobile = fullMobile; }

    public BigDecimal getPricePerTiffin() { return pricePerTiffin; }
    public void setPricePerTiffin(BigDecimal pricePerTiffin) { this.pricePerTiffin = pricePerTiffin; }

    public BigDecimal getAdvanceBalance() { return advanceBalance; }
    public void setAdvanceBalance(BigDecimal advanceBalance) { this.advanceBalance = advanceBalance; }

    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }

    public CustomerStatus getStatus() { return status; }
    public void setStatus(CustomerStatus status) { this.status = status; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
