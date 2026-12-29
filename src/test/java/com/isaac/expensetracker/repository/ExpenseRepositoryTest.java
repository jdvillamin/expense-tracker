package com.isaac.expensetracker.repository;

import com.isaac.expensetracker.model.Expense;
import com.isaac.expensetracker.model.ExpenseCategory;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("Expense Repository Tests")
class ExpenseRepositoryTest {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("Save expense should persist expense")
    void saveExpense_shouldPersistExpense() {
        // Given
        Expense expense = createExpense();

        // When
        Expense saved = expenseRepository.save(expense);

        flushAndClear();

        assertNotNull(saved.getId());

        Expense retrieved = expenseRepository.findById(saved.getId()).orElseThrow();

        // Then
        assertEquals(saved.getId(), retrieved.getId());
        assertEquals(expense.getDescription(), retrieved.getDescription());
        assertEquals(0, expense.getAmount().compareTo(retrieved.getAmount()));
        assertEquals(expense.getCategory(), retrieved.getCategory());
        assertEquals(expense.getExpenseDate(), retrieved.getExpenseDate());
        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    @Test
    @DisplayName("Find by ID when expense exists should return expense")
    void findById_whenExpenseExists_shouldReturnExpense() {
        // Given
        Expense saved = expenseRepository.save(createExpense());
        flushAndClear();

        // When
        Optional<Expense> result = expenseRepository.findById(saved.getId());

        // Then
        assertTrue(result.isPresent());
        assertEquals(saved.getId(), result.orElseThrow().getId());
    }

    @Test
    @DisplayName("Find by ID when expense does not exist should return empty")
    void findById_whenExpenseDoesNotExist_shouldReturnEmpty() {
        // Given
        Long nonExistingId = Long.MAX_VALUE;

        // When
        Optional<Expense> result = expenseRepository.findById(nonExistingId);

        // Then
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Find all should return all expenses")
    void findAll_shouldReturnAllExpenses() {
        // Given
        expenseRepository.save(createExpense());
        expenseRepository.save(
                createExpense(
                        "Bus Fare",
                        new BigDecimal("50.00"),
                        ExpenseCategory.TRANSPORTATION,
                        LocalDate.of(2026, 11, 29)
                )
        );
        expenseRepository.save(
                createExpense(
                        "Electricity",
                        new BigDecimal("1000.00"),
                        ExpenseCategory.BILLS,
                        LocalDate.of(2026, 11, 28)
                )
        );
        flushAndClear();

        // When
        List<Expense> result = expenseRepository.findAll();

        // Then
        assertNotNull(result);
        List<String> descriptions = result.stream().map(Expense::getDescription).toList();
        assertEquals(3, descriptions.size());
        assertTrue(descriptions.containsAll(List.of(
                "Chicken Lunch",
                "Bus Fare",
                "Electricity"
        )));
    }

    @Test
    @DisplayName("Find all when no expenses exist should return empty list")
    void findAll_whenNoExpensesExist_shouldReturnEmptyList() {
        // When
        List<Expense> result = expenseRepository.findAll();

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Update expense should persist updated fields")
    void updateExpense_shouldPersistUpdatedFields() {
        // Given
        Expense saved = expenseRepository.save(createExpense());
        flushAndClear();

        Expense existing = expenseRepository.findById(saved.getId()).orElseThrow();

        Instant originalCreatedAt = existing.getCreatedAt();
        Instant originalUpdatedAt = existing.getUpdatedAt();

        // When
        existing.setDescription("Beef Lunch");
        existing.setAmount(new BigDecimal("200.00"));

        flushAndClear();

        // Then
        Expense updated = expenseRepository.findById(saved.getId()).orElseThrow();
        assertEquals(saved.getId(), updated.getId());
        assertEquals("Beef Lunch", updated.getDescription());
        assertEquals(0, new BigDecimal("200.00").compareTo(updated.getAmount()));
        assertEquals(saved.getCategory(), updated.getCategory());
        assertEquals(saved.getExpenseDate(), updated.getExpenseDate());
        assertEquals(originalCreatedAt, updated.getCreatedAt());
        assertFalse(updated.getUpdatedAt().isBefore(originalUpdatedAt));
    }

    @Test
    @DisplayName("Delete expense should remove persisted expense")
    void deleteExpense_shouldRemoveExpense() {
        // Given
        Expense saved = expenseRepository.save(createExpense());

        Long id = saved.getId();

        flushAndClear();

        // When
        Expense existing = expenseRepository.findById(id).orElseThrow();

        expenseRepository.delete(existing);

        flushAndClear();

        // Then
        assertTrue(expenseRepository.findById(id).isEmpty());
    }

    @Test
    @DisplayName("Save expense when description is null should throw exception")
    void saveExpense_whenDescriptionIsNull_shouldThrowException() {
        // Given
        Expense expense = createExpense();
        expense.setDescription(null);

        // When/Then
        assertThrows(
                DataIntegrityViolationException.class,
                () -> expenseRepository.saveAndFlush(expense)
        );
    }

    @Test
    @DisplayName("Save expense when description has max length should persist expense")
    void saveExpense_whenDescriptionHasMaxLength_shouldPersistExpense() {
        // Given
        Expense expense = createExpense();
        String description = "a".repeat(255);
        expense.setDescription(description);

        // When
        Expense saved = expenseRepository.save(expense);

        flushAndClear();

        Expense retrieved = expenseRepository.findById(saved.getId()).orElseThrow();

        // Then
        assertEquals(255, retrieved.getDescription().length());
        assertEquals(description, retrieved.getDescription());
    }

    @Test
    @DisplayName("Save expense when description exceeds max length should throw exception")
    void saveExpense_whenDescriptionExceedsMaxLength_shouldThrowException() {
        // Given
        Expense expense = createExpense();
        expense.setDescription("a".repeat(256));

        // When/Then
        assertThrows(
                DataIntegrityViolationException.class,
                () -> expenseRepository.saveAndFlush(expense)
        );
    }

    @Test
    @DisplayName("Save expense when amount is null should throw exception")
    void saveExpense_whenAmountIsNull_shouldThrowException() {
        // Given
        Expense expense = createExpense();
        expense.setAmount(null);

        // When/Then
        assertThrows(
                DataIntegrityViolationException.class,
                () -> expenseRepository.saveAndFlush(expense)
        );
    }

    @Test
    @DisplayName("Save expense when amount has max precision should persist expense")
    void saveExpense_whenAmountHasMaxPrecision_shouldPersistExpense() {
        // Given
        Expense expense = createExpense();
        expense.setAmount(new BigDecimal("9999999999.99"));

        // When
        Expense saved = expenseRepository.save(expense);

        flushAndClear();

        Expense retrieved = expenseRepository.findById(saved.getId()).orElseThrow();

        // Then
        assertEquals(0, saved.getAmount().compareTo(retrieved.getAmount()));
    }

    @Test
    @DisplayName("Save expense when amount exceeds max precision should throw exception")
    void saveExpense_whenAmountExceedsMaxPrecision_shouldThrowException() {
        // Given
        Expense expense = createExpense();
        expense.setAmount(new BigDecimal("10000000000.00"));

        // When
        assertThrows(
                DataIntegrityViolationException.class,
                () -> expenseRepository.saveAndFlush(expense)
        );
    }

    @Test
    @DisplayName("Save expense when category is null should throw exception")
    void saveExpense_whenCategoryIsNull_shouldThrowException() {
        // Given
        Expense expense = createExpense();
        expense.setCategory(null);

        // When/Then
        assertThrows(
                DataIntegrityViolationException.class,
                () -> expenseRepository.saveAndFlush(expense)
        );
    }

    @Test
    @DisplayName("Save expense when expense date is null should throw exception")
    void saveExpense_whenExpenseDateIsNull_shouldThrowException() {
        // Given
        Expense expense = createExpense();
        expense.setExpenseDate(null);

        // When/Then
        assertThrows(
                DataIntegrityViolationException.class,
                () -> expenseRepository.saveAndFlush(expense)
        );
    }

    @Test
    @DisplayName("Save expense should persist amount with correct scale")
    void saveExpense_shouldPersistAmountWithCorrectScale() {
        // Given
        Expense expense = createExpense();
        expense.setAmount(new BigDecimal("155.5"));

        // When
        Expense saved = expenseRepository.save(expense);

        flushAndClear();

        Expense retrieved = expenseRepository.findById(saved.getId()).orElseThrow();

        // Then
        assertEquals(0, saved.getAmount().compareTo(retrieved.getAmount()));
        assertEquals(2, retrieved.getAmount().scale());
    }

    @Test
    @DisplayName("Save expense when amount exceeds scale should round amount")
    void saveExpense_whenAmountExceedsScale_shouldRoundAmount() {
        // Given
        Expense expense = createExpense();
        expense.setAmount(new BigDecimal("155.126"));

        // When
        Expense saved = expenseRepository.save(expense);

        flushAndClear();

        Expense retrieved = expenseRepository.findById(saved.getId()).orElseThrow();

        // Then
        assertEquals(0, retrieved.getAmount().compareTo(new BigDecimal("155.13")));
        assertEquals(2, retrieved.getAmount().scale());
    }

    @Test
    @DisplayName("Save expense should store category as string")
    void saveExpense_shouldStoreCategoryAsString() {
        // Given
        Expense expense = createExpense();
        expense.setCategory(ExpenseCategory.FOOD);

        // When
        Expense saved = expenseRepository.save(expense);

        flushAndClear();

        Object result = entityManager.createNativeQuery(
                "SELECT category FROM expenses WHERE id = :id"
        )
                .setParameter("id", saved.getId())
                .getSingleResult();

        // Then
        String category = assertInstanceOf(String.class, result);
        assertEquals("FOOD", category);
    }

    @Test
    @DisplayName("Update expense should regenerate update timestamp")
    void updateExpense_shouldRegenerateUpdateTimestamp() {
        // Given
        Expense expense = createExpense();
        Instant historicalTimestamp = Instant.parse("2020-01-01T00:00:00Z");
        String description = "Beef Lunch";

        Expense saved = expenseRepository.save(expense);

        flushAndClear();

        int affectedRows = entityManager.createNativeQuery(
                "UPDATE expenses SET updated_at = :updatedAt WHERE id = :id"
        )
                .setParameter("updatedAt", historicalTimestamp)
                .setParameter("id", saved.getId())
                .executeUpdate();

        assertEquals(1, affectedRows);

        Expense retrieved = expenseRepository.findById(saved.getId()).orElseThrow();

        assertEquals(historicalTimestamp, retrieved.getUpdatedAt());

        // When
        retrieved.setDescription(description);

        flushAndClear();

        // Then
        retrieved = expenseRepository.findById(retrieved.getId()).orElseThrow();

        assertTrue(historicalTimestamp.isBefore(retrieved.getUpdatedAt()));
        assertEquals(description, retrieved.getDescription());
    }

    @Test
    @DisplayName("Update expense should not modify creation timestamp")
    void updateExpense_shouldNotModifyCreationTimestamp() {
        // Given
        Expense expense = createExpense();
        Instant historicalTimestamp = Instant.parse("2020-01-01T00:00:00Z");
        String description = "Beef Lunch";

        Expense saved = expenseRepository.save(expense);

        flushAndClear();

        Expense retrieved = expenseRepository.findById(saved.getId()).orElseThrow();

        Instant originalTimestamp = retrieved.getCreatedAt();

        // When
        retrieved.setCreatedAt(historicalTimestamp);
        retrieved.setDescription(description);

        flushAndClear();

        // Then
        Expense updated = expenseRepository.findById(saved.getId()).orElseThrow();
        assertEquals(originalTimestamp, updated.getCreatedAt());
        assertEquals(description, updated.getDescription());

    }

    private Expense createExpense() {
        return createExpense(
                "Chicken Lunch",
                new BigDecimal("155.00"),
                ExpenseCategory.FOOD,
                LocalDate.of(2026, 11, 25)
        );
    }

    private Expense createExpense(
            String description,
            BigDecimal amount,
            ExpenseCategory category,
            LocalDate expenseDate
    ) {
        return Expense.builder()
                .description(description)
                .amount(amount)
                .category(category)
                .expenseDate(expenseDate)
                .build();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
