package com.smartmess.dto.billing;

import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

public class ApplyAdvanceRequest {
    @DecimalMin(value = "0.01", message = "Amount must be positive")
    private BigDecimal amount;

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
