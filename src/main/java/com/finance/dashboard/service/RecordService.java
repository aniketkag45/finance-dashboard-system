package com.finance.dashboard.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.finance.dashboard.dto.CreateRecordRequestDTO;
import com.finance.dashboard.dto.RecordResponseDTO;
import com.finance.dashboard.dto.UpdateRecordRequestDTO;
import com.finance.dashboard.exception.ResourceNotFoundException;
import com.finance.dashboard.model.FinancialRecord;
import com.finance.dashboard.model.User;
import com.finance.dashboard.repository.RecordRepository;
import com.finance.dashboard.repository.UserRepository;

@Service
public class RecordService {

    @Autowired
    private RecordRepository recordRepository;

    @Autowired
    private UserRepository userRepository;

    private boolean isVisible(FinancialRecord record) {
        return !Boolean.TRUE.equals(record.getDeleted());
    }

    private RecordResponseDTO toDto(FinancialRecord record) {
        RecordResponseDTO response = new RecordResponseDTO();
        response.setId(record.getId());
        response.setAmount(record.getAmount());
        response.setCategory(record.getCategory());
        response.setNotes(record.getNotes());
        response.setDate(record.getDate());
        response.setType(record.getType());
        response.setCreatedBy(record.getCreatedBy() != null ? record.getCreatedBy().getEmail() : null);
        return response;
    }

    private Comparator<FinancialRecord> buildComparator(String sortBy, String dir) {
        String column = sortBy == null ? "date" : sortBy.trim().toLowerCase();

        Comparator<FinancialRecord> comparator = switch (column) {
            case "amount" -> Comparator.comparing(
                    FinancialRecord::getAmount,
                    Comparator.nullsLast(Double::compareTo));
            case "category" -> Comparator.comparing(
                    record -> record.getCategory() == null ? "" : record.getCategory().toLowerCase());
            case "type" -> Comparator.comparing(
                    record -> record.getType() == null ? "" : record.getType().name().toLowerCase());
            case "createdby" -> Comparator.comparing(
                    record -> record.getCreatedBy() == null ? "" : record.getCreatedBy().getEmail().toLowerCase());
            default -> Comparator.comparing(
                    FinancialRecord::getDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
        };

        if ("desc".equalsIgnoreCase(dir)) {
            comparator = comparator.reversed();
        }

        return comparator;
    }

    private List<FinancialRecord> applyFilters(
            String category,
            String type,
            LocalDate fromDate,
            LocalDate toDate,
            String q,
            String sortBy,
            String dir) {

        String query = q == null ? "" : q.trim().toLowerCase();

        return recordRepository.findAll().stream()
                .filter(this::isVisible)
                .filter(record -> category == null
                        || (record.getCategory() != null && record.getCategory().equalsIgnoreCase(category)))
                .filter(record -> type == null
                        || (record.getType() != null && record.getType().name().equalsIgnoreCase(type)))
                .filter(record -> fromDate == null || !record.getDate().isBefore(fromDate))
                .filter(record -> toDate == null || !record.getDate().isAfter(toDate))
                .filter(record -> query.isEmpty()
                        || (record.getCategory() != null && record.getCategory().toLowerCase().contains(query))
                        || (record.getNotes() != null && record.getNotes().toLowerCase().contains(query)))
                .sorted(buildComparator(sortBy, dir))
                .toList();
    }

    public RecordResponseDTO createRecord(CreateRecordRequestDTO request) {
        FinancialRecord record = new FinancialRecord();
        record.setAmount(request.getAmount());
        record.setCategory(request.getCategory());
        record.setNotes(request.getNotes());
        record.setDate(request.getDate());
        record.setType(request.getType());
        record.setDeleted(false);
        record.setDeletedAt(null);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUserEmail = auth.getName();

        User currentUser = userRepository.findByEmailIgnoreCase(currentUserEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found: " + currentUserEmail));

        record.setCreatedBy(currentUser);

        FinancialRecord saved = recordRepository.save(record);
        return toDto(saved);
    }

    public List<RecordResponseDTO> getAllRecords() {
        return applyFilters(null, null, null, null, null, "date", "desc")
                .stream()
                .map(this::toDto)
                .toList();
    }

    public Page<RecordResponseDTO> getPagedRecords(
            String category,
            String type,
            LocalDate fromDate,
            LocalDate toDate,
            String q,
            int page,
            int size,
            String sortBy,
            String dir) {

        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);

        List<FinancialRecord> filtered = applyFilters(category, type, fromDate, toDate, q, sortBy, dir);

        int start = (int) Math.min((long) safePage * safeSize, filtered.size());
        int end = Math.min(start + safeSize, filtered.size());

        List<RecordResponseDTO> content = filtered.subList(start, end)
                .stream()
                .map(this::toDto)
                .toList();

        return new PageImpl<>(content, PageRequest.of(safePage, safeSize), filtered.size());
    }

    public List<RecordResponseDTO> filterRecords(String category, String type, LocalDate fromDate, LocalDate toDate) {
        return applyFilters(category, type, fromDate, toDate, null, "date", "desc")
                .stream()
                .map(this::toDto)
                .toList();
    }

    public RecordResponseDTO updateRecord(Long id, UpdateRecordRequestDTO updated) {
        FinancialRecord record = recordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found with id: " + id));

        if (Boolean.TRUE.equals(record.getDeleted())) {
            throw new ResourceNotFoundException("Record not found with id: " + id);
        }

        record.setAmount(updated.getAmount());
        record.setCategory(updated.getCategory());
        record.setType(updated.getType());
        record.setDate(updated.getDate());
        record.setNotes(updated.getNotes());

        FinancialRecord saved = recordRepository.save(record);
        return toDto(saved);
    }

    public void deleteRecord(Long id) {
        FinancialRecord record = recordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found with id: " + id));

        if (Boolean.TRUE.equals(record.getDeleted())) {
            throw new ResourceNotFoundException("Record not found with id: " + id);
        }

        record.setDeleted(true);
        record.setDeletedAt(LocalDateTime.now());
        recordRepository.save(record);
    }
}