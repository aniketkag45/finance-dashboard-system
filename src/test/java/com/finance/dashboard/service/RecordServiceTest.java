package com.finance.dashboard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.finance.dashboard.dto.CreateRecordRequestDTO;
import com.finance.dashboard.dto.UpdateRecordRequestDTO;
import com.finance.dashboard.enums.RecordType;
import com.finance.dashboard.model.FinancialRecord;
import com.finance.dashboard.model.User;
import com.finance.dashboard.repository.RecordRepository;
import com.finance.dashboard.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class RecordServiceTest {

    @Mock
    private RecordRepository recordRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RecordService recordService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createRecordUsesAuthenticatedUser() {
        authenticateAs("admin@dashboard.com");

        User user = new User(1L, "Admin User", "password", "admin@dashboard.com",
                com.finance.dashboard.enums.Role.ADMIN, true);
        when(userRepository.findByEmailIgnoreCase("admin@dashboard.com")).thenReturn(Optional.of(user));
        when(recordRepository.save(any(FinancialRecord.class))).thenAnswer(invocation -> {
            FinancialRecord record = invocation.getArgument(0);
            record.setId(20L);
            return record;
        });

        CreateRecordRequestDTO request = new CreateRecordRequestDTO();
        request.setAmount(250.0);
        request.setCategory("Food");
        request.setType(RecordType.EXPENSE);
        request.setDate(LocalDate.of(2026, 4, 5));
        request.setNotes("Lunch");

        var response = recordService.createRecord(request);

        assertEquals(20L, response.getId());
        assertEquals("admin@dashboard.com", response.getCreatedBy());

        ArgumentCaptor<FinancialRecord> captor = ArgumentCaptor.forClass(FinancialRecord.class);
        verify(recordRepository).save(captor.capture());
        assertEquals(false, captor.getValue().getDeleted());
        assertEquals(null, captor.getValue().getDeletedAt());
        assertEquals(user, captor.getValue().getCreatedBy());
    }

    @Test
    void getAllRecordsSkipsDeletedEntries() {
        FinancialRecord active = new FinancialRecord(1L, 100.0, RecordType.INCOME, "Salary", LocalDate.of(2026, 4, 5),
                "Payday", null, false, null);
        FinancialRecord deleted = new FinancialRecord(2L, 40.0, RecordType.EXPENSE, "Food", LocalDate.of(2026, 4, 4),
                "Lunch", null, true, LocalDateTime.now());

        when(recordRepository.findAll()).thenReturn(List.of(active, deleted));

        var response = recordService.getAllRecords();

        assertEquals(1, response.size());
        assertEquals(1L, response.get(0).getId());
    }

    @Test
    void updateRecordChangesFields() {
        FinancialRecord record = new FinancialRecord(3L, 50.0, RecordType.EXPENSE, "Transport",
                LocalDate.of(2026, 4, 1), "Bus", null, false, null);
        when(recordRepository.findById(3L)).thenReturn(Optional.of(record));
        when(recordRepository.save(any(FinancialRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateRecordRequestDTO request = new UpdateRecordRequestDTO();
        request.setAmount(75.0);
        request.setCategory("Travel");
        request.setType(RecordType.EXPENSE);
        request.setDate(LocalDate.of(2026, 4, 2));
        request.setNotes("Taxi");

        var response = recordService.updateRecord(3L, request);

        assertEquals(75.0, response.getAmount());
        assertEquals("Travel", response.getCategory());
        assertEquals(LocalDate.of(2026, 4, 2), response.getDate());
    }

    @Test
    void deleteRecordMarksRecordAsDeleted() {
        FinancialRecord record = new FinancialRecord(4L, 25.0, RecordType.EXPENSE, "Coffee", LocalDate.of(2026, 4, 3),
                "Morning coffee", null, false, null);
        when(recordRepository.findById(4L)).thenReturn(Optional.of(record));
        when(recordRepository.save(any(FinancialRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        recordService.deleteRecord(4L);

        ArgumentCaptor<FinancialRecord> captor = ArgumentCaptor.forClass(FinancialRecord.class);
        verify(recordRepository).save(captor.capture());
        assertEquals(true, captor.getValue().getDeleted());
        assertNotNull(captor.getValue().getDeletedAt());
    }

    @Test
    void getPagedRecordsReturnsExpectedPage() {
        FinancialRecord first = new FinancialRecord(1L, 200.0, RecordType.INCOME, "Salary", LocalDate.of(2026, 4, 10),
                null, null, false, null);
        FinancialRecord second = new FinancialRecord(2L, 50.0, RecordType.EXPENSE, "Food", LocalDate.of(2026, 4, 9),
                null, null, false, null);

        when(recordRepository.findAll()).thenReturn(List.of(first, second));

        Page<?> page = recordService.getPagedRecords(null, null, null, null, null, 0, 1, "date", "desc");

        assertEquals(2, page.getTotalElements());
        assertEquals(1, page.getContent().size());
    }

    private void authenticateAs(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password"));
    }
}
