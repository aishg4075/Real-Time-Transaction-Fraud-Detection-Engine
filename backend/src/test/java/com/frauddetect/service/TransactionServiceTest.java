package com.frauddetect.service;

import com.frauddetect.model.Transaction;
import com.frauddetect.repository.TransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for TransactionService.
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository txnRepo;

    @InjectMocks
    private TransactionService transactionService;

    private Transaction createTransaction(UUID id, String txnId, String userRef) {
        return new Transaction(
                id, txnId, userRef, "MCH001", BigDecimal.valueOf(150), "USD", "USA", "NY",
                BigDecimal.valueOf(40.7), BigDecimal.valueOf(-74.0),
                "online", "credit", false, Instant.now(), null
        );
    }

    @Test
    @DisplayName("save() delegates to repository and returns saved transaction")
    void testSaveTransaction() {
        UUID savedId = UUID.randomUUID();
        Transaction input = createTransaction(null, "TXN001", "USR001");
        Transaction saved = createTransaction(savedId, "TXN001", "USR001");

        when(txnRepo.save(input)).thenReturn(saved);

        Transaction result = transactionService.save(input);

        assertNotNull(result, "Saved transaction should not be null");
        assertEquals(savedId, result.id(), "Returned transaction should have the ID assigned by the repository");
        assertEquals("TXN001", result.transactionId());
        verify(txnRepo).save(input);
    }

    @Test
    @DisplayName("findById() returns Optional with transaction when found")
    void testFindById() {
        UUID id = UUID.randomUUID();
        Transaction txn = createTransaction(id, "TXN002", "USR001");

        when(txnRepo.findById(id)).thenReturn(Optional.of(txn));

        Optional<Transaction> result = transactionService.findById(id);

        assertTrue(result.isPresent(), "Should find transaction by UUID");
        assertEquals(id, result.get().id());
        assertEquals("TXN002", result.get().transactionId());
        verify(txnRepo).findById(id);
    }

    @Test
    @DisplayName("findByTransactionId() returns Optional with transaction when found")
    void testFindByTransactionId() {
        UUID id = UUID.randomUUID();
        Transaction txn = createTransaction(id, "TXN003", "USR001");

        when(txnRepo.findByTransactionId("TXN003")).thenReturn(Optional.of(txn));

        Optional<Transaction> result = transactionService.findByTransactionId("TXN003");

        assertTrue(result.isPresent(), "Should find transaction by transactionId string");
        assertEquals("TXN003", result.get().transactionId());
        verify(txnRepo).findByTransactionId("TXN003");
    }

    @Test
    @DisplayName("getRecentForUser() returns list of recent transactions for the given user")
    void testGetRecentForUser() {
        Transaction txn1 = createTransaction(UUID.randomUUID(), "TXN004", "USR002");
        Transaction txn2 = createTransaction(UUID.randomUUID(), "TXN005", "USR002");
        List<Transaction> expected = List.of(txn1, txn2);

        when(txnRepo.findRecentByUserRef("USR002", 10)).thenReturn(expected);

        List<Transaction> result = transactionService.getRecentForUser("USR002", 10);

        assertNotNull(result, "Result list should not be null");
        assertEquals(2, result.size(), "Should return 2 transactions");
        assertEquals("TXN004", result.get(0).transactionId());
        assertEquals("TXN005", result.get(1).transactionId());
        verify(txnRepo).findRecentByUserRef("USR002", 10);
    }
}
