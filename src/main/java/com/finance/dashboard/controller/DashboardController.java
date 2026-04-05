package com.finance.dashboard.controller;

import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.finance.dashboard.dto.DashboardSummaryResponseDTO;
import com.finance.dashboard.dto.MonthlyTrendResponseDTO;
import com.finance.dashboard.dto.RecordResponseDTO;
import com.finance.dashboard.service.DashboardService;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponseDTO> getSummary() {
        return ResponseEntity.ok(dashboardService.getSummary());
    }

    @GetMapping("/recent")
    public ResponseEntity<List<RecordResponseDTO>> getRecent() {
        return ResponseEntity.ok(dashboardService.getRecentTransactions());
    }

    @GetMapping("/trends/monthly")
    public ResponseEntity<List<MonthlyTrendResponseDTO>> getMonthlyTrends(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(dashboardService.getMonthlyTrends(fromDate, toDate));
    }
}
