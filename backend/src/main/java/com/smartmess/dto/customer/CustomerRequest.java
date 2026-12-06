package com.smartmess.dto.customer;

import com.smartmess.entity.enums.CustomerStatus;
import com.smartmess.entity.enums.Gender;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class CustomerRequest {

    @NotBlank(message = "Customer name is required")
    @Size(max = 120, message = "Name must not exceed 120 characters")
    private String fullName;

    @NotNull(message = "Gender is required")
    private Gender gender;

    @NotBlank(message = "Country code is required")
    @Pattern(regexp = "^\\+?[1-9][0-9]{0,3}$", message = "Invalid country code (e.g. +91)")
    private String countryCode = "+91";

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{7,15}$", message = "Mobile number must be 7 to 15 digits")
    private String mobileNumber;

    @NotNull(message = "Price per tiffin is required")
    @DecimalMin(value = "1.00", message = "Price per tiffin must be at least 1.00")
    private BigDecimal pricePerTiffin;

    @DecimalMin(value = "0.00", message = "Advance payment cannot be negative")
    private BigDecimal advanceBalance = BigDecimal.ZERO;

    @NotNull(message = "Joining date is required")
    private LocalDate joiningDate;

    @NotNull(message = "Status is required")
    private CustomerStatus status = CustomerStatus.ACTIVE;

    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }

    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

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
}
