package com.paypal.transaction_service.service;

import com.paypal.transaction_service.entity.Transaction;
import jakarta.validation.Valid;

import java.util.List;

public interface TransactionService {


    Transaction getTransactionById(Long id);

    List<Transaction> getTransactionsByUser(Long userId);

    Transaction createTransaction(@Valid Transaction transaction);
}
