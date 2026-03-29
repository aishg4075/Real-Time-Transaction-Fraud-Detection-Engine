package com.frauddetect.service;

import com.frauddetect.model.Transaction;
import com.frauddetect.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransactionService {

    private final TransactionRepository txnRepo;

    public TransactionService(TransactionRepository txnRepo) {
        this.txnRepo = txnRepo;
    }

    public Transaction save(Transaction txn) {
        return txnRepo.save(txn);
    }

    public Optional<Transaction> findById(UUID id) {
        return txnRepo.findById(id);
    }

    public Optional<Transaction> findByTransactionId(String transactionId) {
        return txnRepo.findByTransactionId(transactionId);
    }

    public List<Transaction> getRecentForUser(String userRef, int limit) {
        return txnRepo.findRecentByUserRef(userRef, limit);
    }
}
