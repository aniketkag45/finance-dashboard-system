package com.finance.dashboard.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.finance.dashboard.enums.RecordType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinancialRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double amount;

    @Enumerated(EnumType.STRING)
    private RecordType type; // INCOME / EXPENSE

    private String category;

    private LocalDate date;

    private String notes;

    @ManyToOne
    private User createdBy;

    private Boolean deleted = false;

    private LocalDateTime deletedAt;

    @PrePersist
    public void setDefaults() {
        if (this.deleted == null) {
            this.deleted = false;
        }
    }
}
