package com.finance.dashboard.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finance.dashboard.dto.DashboardSummaryResponseDTO;
import com.finance.dashboard.dto.MonthlyTrendResponseDTO;
import com.finance.dashboard.dto.RecordResponseDTO;
import com.finance.dashboard.model.FinancialRecord;
import com.finance.dashboard.repository.RecordRepository;

@Service
public class DashboardService {

    @Autowired
    private RecordRepository recordRepository;

    private List<FinancialRecord> activeRecords() {
        return recordRepository.findAll().stream()
                .filter(record -> !Boolean.TRUE.equals(record.getDeleted()))
                .toList();
    }

    public DashboardSummaryResponseDTO getSummary() {

        List<FinancialRecord> records = activeRecords();

        double totalIncome = 0;
        double totalExpense = 0;

        Map<String, Double> categoryTotals = new HashMap<>();

        for (FinancialRecord record : records) {

            if (record.getType().name().equals("INCOME")) {
                totalIncome += record.getAmount();
            } else {
                totalExpense += record.getAmount();
            }

            categoryTotals.put(
                    record.getCategory(),
                    categoryTotals.getOrDefault(record.getCategory(), 0.0) + record.getAmount());
        }

        DashboardSummaryResponseDTO response = new DashboardSummaryResponseDTO();
        response.setTotalIncome(totalIncome);
        response.setTotalExpense(totalExpense);
        response.setNetBalance(totalIncome - totalExpense);
        response.setCategoryBreakdown(categoryTotals);

        return response;
    }

    public List<RecordResponseDTO> getRecentTransactions() {
        return activeRecords()
                .stream()
                .sorted((a, b) -> b.getDate().compareTo(a.getDate()))
                .limit(5)
                .map(record -> {
                    RecordResponseDTO response = new RecordResponseDTO();
                    response.setId(record.getId());
                    response.setAmount(record.getAmount());
                    response.setCategory(record.getCategory());
                    response.setNotes(record.getNotes());
                    response.setDate(record.getDate());
                    response.setType(record.getType());
                    response.setCreatedBy(record.getCreatedBy() != null ? record.getCreatedBy().getEmail() : null);
                    return response;
                })
                .toList();
    }

    public List<MonthlyTrendResponseDTO> getMonthlyTrends(LocalDate fromDate, LocalDate toDate) {
        List<FinancialRecord> filtered = activeRecords().stream()
                .filter(r -> fromDate == null || !r.getDate().isBefore(fromDate))
                .filter(r -> toDate == null || !r.getDate().isAfter(toDate))
                .toList();

        Map<YearMonth, double[]> bucket = new LinkedHashMap<>();
        for (FinancialRecord r : filtered) {
            YearMonth ym = YearMonth.from(r.getDate());
            bucket.putIfAbsent(ym, new double[] { 0.0, 0.0 }); // [income, expense]
            if (r.getType().name().equals("INCOME")) {
                bucket.get(ym)[0] += r.getAmount();
            } else {
                bucket.get(ym)[1] += r.getAmount();
            }
        }

        List<MonthlyTrendResponseDTO> result = new ArrayList<>();
        bucket.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
                .forEach(entry -> {
                    double income = entry.getValue()[0];
                    double expense = entry.getValue()[1];
                    MonthlyTrendResponseDTO row = new MonthlyTrendResponseDTO();
                    row.setMonth(entry.getKey().toString());
                    row.setIncome(income);
                    row.setExpense(expense);
                    row.setNet(income - expense);
                    result.add(row);
                });

        return result;
    }
}