package com.smartmess.dto.customer;

import com.smartmess.entity.enums.CustomerStatus;
import com.smartmess.entity.enums.Gender;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class CustomerResponse {
    private Long id;
    private String customerCode;
    private String fullName;
    private Gender gender;
    private String countryCode;
    private String mobileNumber;
    private String fullMobile;
    private BigDecimal pricePerTiffin;
    private BigDecimal advanceBalance;
    private BigDecimal pendingDue;
    private LocalDate joiningDate;
    private CustomerStatus status;
    private String address;
    private LocalDateTime createdAt;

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

    public BigDecimal getPendingDue() { return pendingDue; }
    public void setPendingDue(BigDecimal pendingDue) { this.pendingDue = pendingDue; }

    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }

    public CustomerStatus getStatus() { return status; }
    public void setStatus(CustomerStatus status) { this.status = status; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
