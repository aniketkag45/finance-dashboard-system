package com.finance.dashboard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.finance.dashboard.dto.DashboardSummaryResponseDTO;
import com.finance.dashboard.enums.RecordType;
import com.finance.dashboard.model.FinancialRecord;
import com.finance.dashboard.repository.RecordRepository;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private RecordRepository recordRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void getSummaryIgnoresSoftDeletedRecords() {
        FinancialRecord income = new FinancialRecord(1L, 1000.0, RecordType.INCOME, "Salary", LocalDate.of(2026, 4, 1),
                null, null, false, null);
        FinancialRecord expense = new FinancialRecord(2L, 300.0, RecordType.EXPENSE, "Food", LocalDate.of(2026, 4, 2),
                null, null, false, null);
        FinancialRecord deleted = new FinancialRecord(3L, 999.0, RecordType.EXPENSE, "Ignored",
                LocalDate.of(2026, 4, 3), null, null, true, LocalDateTime.now());

        when(recordRepository.findAll()).thenReturn(List.of(income, expense, deleted));

        DashboardSummaryResponseDTO response = dashboardService.getSummary();

        assertEquals(1000.0, response.getTotalIncome());
        assertEquals(300.0, response.getTotalExpense());
        assertEquals(700.0, response.getNetBalance());
        assertEquals(2, response.getCategoryBreakdown().size());
        assertEquals(1000.0, response.getCategoryBreakdown().get("Salary"));
        assertEquals(300.0, response.getCategoryBreakdown().get("Food"));
    }

    @Test
    void getRecentTransactionsReturnsLatestFive() {
        when(recordRepository.findAll()).thenReturn(List.of(
                new FinancialRecord(1L, 10.0, RecordType.EXPENSE, "A", LocalDate.of(2026, 4, 1), null, null, false,
                        null),
                new FinancialRecord(2L, 20.0, RecordType.EXPENSE, "B", LocalDate.of(2026, 4, 2), null, null, false,
                        null),
                new FinancialRecord(3L, 30.0, RecordType.EXPENSE, "C", LocalDate.of(2026, 4, 3), null, null, false,
                        null),
                new FinancialRecord(4L, 40.0, RecordType.EXPENSE, "D", LocalDate.of(2026, 4, 4), null, null, false,
                        null),
                new FinancialRecord(5L, 50.0, RecordType.EXPENSE, "E", LocalDate.of(2026, 4, 5), null, null, false,
                        null),
                new FinancialRecord(6L, 60.0, RecordType.EXPENSE, "F", LocalDate.of(2026, 4, 6), null, null, false,
                        null)));

        var response = dashboardService.getRecentTransactions();

        assertEquals(5, response.size());
        assertEquals(6L, response.get(0).getId());
        assertEquals(2L, response.get(4).getId());
    }

    @Test
    void getMonthlyTrendsGroupsByMonth() {
        when(recordRepository.findAll()).thenReturn(List.of(
                new FinancialRecord(1L, 100.0, RecordType.INCOME, "Salary", LocalDate.of(2026, 4, 1), null, null, false,
                        null),
                new FinancialRecord(2L, 40.0, RecordType.EXPENSE, "Food", LocalDate.of(2026, 4, 2), null, null, false,
                        null),
                new FinancialRecord(3L, 60.0, RecordType.INCOME, "Bonus", LocalDate.of(2026, 5, 1), null, null, false,
                        null)));

        var response = dashboardService.getMonthlyTrends(null, null);

        assertEquals(2, response.size());
        assertEquals("2026-04", response.get(0).getMonth());
        assertEquals(100.0, response.get(0).getIncome());
        assertEquals(40.0, response.get(0).getExpense());
        assertEquals(60.0, response.get(0).getNet());
    }
}
