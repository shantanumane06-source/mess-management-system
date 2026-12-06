package com.smartmess.dto.billing;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class GenerateBillsRequest {
    @NotNull
    @Min(2020) @Max(2100)
    private Integer year;

    @NotNull
    @Min(1) @Max(12)
    private Integer month;

    private boolean regenerateDrafts = false;
    private boolean autoApplyAdvance = false;

    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }

    public Integer getMonth() { return month; }
    public void setMonth(Integer month) { this.month = month; }

    public boolean isRegenerateDrafts() { return regenerateDrafts; }
    public void setRegenerateDrafts(boolean regenerateDrafts) { this.regenerateDrafts = regenerateDrafts; }

    public boolean isAutoApplyAdvance() { return autoApplyAdvance; }
    public void setAutoApplyAdvance(boolean autoApplyAdvance) { this.autoApplyAdvance = autoApplyAdvance; }
}
