package com.isaac.expensetracker.service;

import com.isaac.expensetracker.dto.CreateExpenseRequest;
import com.isaac.expensetracker.dto.ExpenseResponse;
import com.isaac.expensetracker.dto.UpdateExpenseRequest;
import com.isaac.expensetracker.exception.ExpenseNotFoundException;
import com.isaac.expensetracker.model.Expense;
import com.isaac.expensetracker.model.ExpenseCategory;

import com.isaac.expensetracker.repository.ExpenseRepository;
import com.isaac.expensetracker.service.impl.ExpenseServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("Expense Service Unit Tests")
public class ExpenseServiceImplTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @InjectMocks
    private ExpenseServiceImpl expenseService;

    private AutoCloseable closeable;

    @BeforeEach
    void setUp() {
        closeable = MockitoAnnotations.openMocks(this);
    }

    @AfterEach
    void tearDown() throws Exception {
        closeable.close();
    }

    @Test
    @DisplayName("Create expense should return created expense")
    void createExpense_shouldSaveExpenseWithGeneratedIdAndTimestamps() {
        // Given
        CreateExpenseRequest request = createValidCreateExpenseRequest(
                "Balibago to BGC Bus",
                new BigDecimal("122.00"),
                ExpenseCategory.TRANSPORTATION,
                LocalDate.of(2026, 10, 15)
        );

        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> {
                    Expense expense = invocation.getArgument(0);

                    Instant now = Instant.now();

                    expense.setId(1L);
                    expense.setCreatedAt(now);
                    expense.setUpdatedAt(now);

                    return expense;
                });

        // When
        ExpenseResponse response = expenseService.createExpense(request);

        // Then
        assertNotNull(response);
        assertNotNull(response.getId());
        assertExpenseMatchesRequest(request, response);
        assertTimestampsInitialized(response);

        verify(expenseRepository).save(any(Expense.class));
    }

    @Test
    @DisplayName("Get all expenses should return all expenses")
    void getAllExpenses_shouldReturnAllExpenses() {
        // Given
        Instant now = Instant.now();

        Expense expense1 = createExpense(
                1L,
                "Chicken Lunch",
                new BigDecimal("155.00"),
                ExpenseCategory.FOOD,
                LocalDate.of(2026, 10, 13),
                now,
                now
        );
        Expense expense2 = createExpense(
                2L,
                "BGC to Balibago Bus",
                new BigDecimal("122.00"),
                ExpenseCategory.TRANSPORTATION,
                LocalDate.of(2026, 10, 13),
                now,
                now
        );
        List<Expense> expenses = List.of(expense1, expense2);

        when(expenseRepository.findAll())
                .thenReturn(expenses);

        // When
        List<ExpenseResponse> responses = expenseService.getAllExpenses();

        // Then
        assertNotNull(responses);
        assertEquals(2, responses.size());

        ExpenseResponse actual1 = responses.stream()
                .filter(e -> e.getId().equals(expense1.getId()))
                .findFirst()
                .orElseThrow();

        ExpenseResponse actual2 = responses.stream()
                .filter(e -> e.getId().equals(expense2.getId()))
                .findFirst()
                .orElseThrow();

        assertExpenseResponseMatchesExpense(expense1, actual1);
        assertExpenseResponseMatchesExpense(expense2, actual2);

        verify(expenseRepository).findAll();
    }

    @Test
    @DisplayName("Get expense by ID should return expense")
    void getExpenseById_shouldReturnExpense() {
        // Given
        Long id = 1L;
        Instant now = Instant.now();

        Expense expense = createExpense(
                id,
                "Chicken Lunch",
                new BigDecimal("155.00"),
                ExpenseCategory.FOOD,
                LocalDate.of(2026, 10, 13),
                now,
                now
        );

        when(expenseRepository.findById(eq(id)))
                .thenReturn(Optional.of(expense));

        // When
        ExpenseResponse response = expenseService.getExpenseById(id);

        // Then
        assertExpenseResponseMatchesExpense(expense, response);
    }

    @Test
    @DisplayName("Get expense by ID when not found should throw not found exception")
    void getExpenseById_whenNotFound_shouldThrowNotFoundException() {
        // Given
        Long nonExistingId = 999L;

        when(expenseRepository.findById(eq(nonExistingId)))
                .thenReturn(Optional.empty());

        // When/Then
        assertThrows(
                ExpenseNotFoundException.class,
                () -> expenseService.getExpenseById(nonExistingId)
        );
    }

    @Test
    @DisplayName("Update expense should update fields and return updated response")
    void updateExpense_shouldUpdateFieldsAndReturnUpdatedResponse() {
        // Given
        Long id = 1L;
        Instant previousCreatedAt = Instant.parse("2026-10-13T10:00:00Z");

        Expense existingExpense = createExpense(
                id,
                "Chicken Lunch",
                new BigDecimal("155.00"),
                ExpenseCategory.FOOD,
                LocalDate.of(2026, 10, 13),
                previousCreatedAt,
                previousCreatedAt
        );

        UpdateExpenseRequest request = createValidUpdateExpenseRequest(
                "Balibago to BGC Bus",
                new BigDecimal("122.00"),
                ExpenseCategory.TRANSPORTATION,
                LocalDate.of(2026, 10, 15)
        );

        when(expenseRepository.findById(id))
                .thenReturn(Optional.of(existingExpense));

        // When
        ExpenseResponse response = expenseService.updateExpense(id, request);

        // Then
        assertNotNull(response);
        assertEquals(id, response.getId());
        assertEquals(previousCreatedAt, response.getCreatedAt());
        assertExpenseMatchesRequest(request, response);

        verify(expenseRepository).findById(id);
        verify(expenseRepository).flush();
    }

    @Test
    @DisplayName("Update expense when not found should throw not found exception")
    void updateExpense_whenNotFound_shouldThrowNotFoundException() {
        // Given
        Long nonExistingId = 999L;
        UpdateExpenseRequest updateRequest = createValidUpdateExpenseRequest(
                "Pork Lunch",
                new BigDecimal("300.00"),
                ExpenseCategory.FOOD,
                LocalDate.of(2026, 10, 14)
        );

        when(expenseRepository.findById(nonExistingId))
                .thenReturn(Optional.empty());

        // When/Then
        assertThrows(
                ExpenseNotFoundException.class,
                () -> expenseService.updateExpense(nonExistingId, updateRequest)
        );
    }

    @Test
    @DisplayName("Delete expense should remove expense")
    void deleteExpense_shouldRemoveExpense() {
        // Given
        Long id = 1L;
        Instant now = Instant.now();
        Expense existingExpense = createExpense(
                id,
                "Chicken Lunch",
                new BigDecimal("155.00"),
                ExpenseCategory.FOOD,
                LocalDate.of(2026, 10, 13),
                now,
                now
        );

        when(expenseRepository.findById(id))
                .thenReturn(Optional.of(existingExpense));

        doNothing().when(expenseRepository).delete(existingExpense);

        // When
        expenseService.deleteExpense(id);

        // Then
        verify(expenseRepository).findById(id);
        verify(expenseRepository).delete(existingExpense);
    }

    @Test
    @DisplayName("Delete expense when not found should throw not found exception")
    void deleteExpense_whenNotFound_shouldThrowNotFoundException() {
        // Given
        Long nonExistingId = 999L;

        when(expenseRepository.findById(nonExistingId))
                .thenReturn(Optional.empty());

        // When/Then
        assertThrows(
                ExpenseNotFoundException.class,
                () -> expenseService.deleteExpense(nonExistingId)
        );

        verify(expenseRepository).findById(nonExistingId);
        verify(expenseRepository, never()).delete(any(Expense.class));
    }

    private CreateExpenseRequest createValidCreateExpenseRequest(
            String description,
            BigDecimal amount,
            ExpenseCategory category,
            LocalDate expenseDate
    ) {
        return CreateExpenseRequest.builder()
                .description(description)
                .amount(amount)
                .category(category)
                .expenseDate(expenseDate)
                .build();
    }

    private UpdateExpenseRequest createValidUpdateExpenseRequest(
            String description,
            BigDecimal amount,
            ExpenseCategory category,
            LocalDate expenseDate
    ) {
        return UpdateExpenseRequest.builder()
                .description(description)
                .amount(amount)
                .category(category)
                .expenseDate(expenseDate)
                .build();
    }

    private Expense createExpense(
            Long id,
            String description,
            BigDecimal amount,
            ExpenseCategory category,
            LocalDate expenseDate,
            Instant createdAt,
            Instant updatedAt
    ) {

        return Expense.builder()
                .id(id)
                .description(description)
                .amount(amount)
                .category(category)
                .expenseDate(expenseDate)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();
    }

    private void assertExpenseMatchesRequest(
            CreateExpenseRequest expected,
            ExpenseResponse actual
    ) {
        assertNotNull(actual);

        assertEquals(expected.getDescription(), actual.getDescription());
        assertEquals(expected.getAmount(), actual.getAmount());
        assertEquals(expected.getCategory(), actual.getCategory());
        assertEquals(expected.getExpenseDate(), actual.getExpenseDate());
    }

    private void assertExpenseMatchesRequest(
            UpdateExpenseRequest expected,
            ExpenseResponse actual
    ) {
        assertNotNull(actual);

        assertEquals(expected.getDescription(), actual.getDescription());
        assertEquals(expected.getAmount(), actual.getAmount());
        assertEquals(expected.getCategory(), actual.getCategory());
        assertEquals(expected.getExpenseDate(), actual.getExpenseDate());
    }

    private void assertExpenseResponseMatchesExpense(
            Expense expense,
            ExpenseResponse expenseResponse
    ) {
        assertNotNull(expense);
        assertNotNull(expenseResponse);

        assertEquals(expense.getId(), expenseResponse.getId());
        assertEquals(expense.getDescription(), expenseResponse.getDescription());
        assertEquals(expense.getAmount(), expenseResponse.getAmount());
        assertEquals(expense.getCategory(), expenseResponse.getCategory());
        assertEquals(expense.getExpenseDate(), expenseResponse.getExpenseDate());
        assertEquals(expense.getCreatedAt(), expenseResponse.getCreatedAt());
        assertEquals(expense.getUpdatedAt(), expenseResponse.getUpdatedAt());
    }

    private void assertTimestampsInitialized(ExpenseResponse response) {
        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getUpdatedAt());

        assertEquals(response.getCreatedAt(), response.getUpdatedAt());
    }
}
