package com.finance.dashboard.dto;

import jakarta.validation.constraints.NotNull;

public class UpdateUserStatusRequestDTO {

    @NotNull(message = "Active status is required")
    private Boolean isActive;

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
