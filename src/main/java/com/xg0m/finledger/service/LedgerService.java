package com.xg0m.finledger.service;

import com.xg0m.finledger.domain.Account;
import com.xg0m.finledger.domain.LedgerEntry;
import com.xg0m.finledger.domain.TransferRecord;
import com.xg0m.finledger.repo.AccountRepository;
import com.xg0m.finledger.repo.LedgerEntryRepository;
import com.xg0m.finledger.repo.TransferRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LedgerService {
    private final AccountRepository accounts;
    private final LedgerEntryRepository entries;
    private final TransferRepository transfers;

    public LedgerService(
            AccountRepository accounts,
            LedgerEntryRepository entries,
            TransferRepository transfers) {
        this.accounts = accounts;
        this.entries = entries;
        this.transfers = transfers;
    }

    @Transactional
    public Account createAccount(String ownerName, String currency, BigDecimal initialBalance) {
        if (initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Initial balance cannot be negative");
        }
        return accounts.save(new Account(ownerName, currency, initialBalance));
    }

    public Account getAccount(UUID id) {
        return accounts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    public List<LedgerEntry> getEntries(UUID accountId) {
        getAccount(accountId);
        return entries.findByAccountIdOrderByCreatedAtDesc(accountId);
    }

    @Transactional
    public TransferRecord transfer(String idempotencyKey, UUID fromId, UUID toId, BigDecimal amount) {
        Optional<TransferRecord> existing = transfers.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        if (fromId.equals(toId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot transfer to the same account");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Transfer amount must be positive");
        }

        Account source = getAccount(fromId);
        Account target = getAccount(toId);

        if (!source.getCurrency().equals(target.getCurrency())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Currency mismatch between accounts");
        }
        if (source.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient funds");
        }

        source.debit(amount);
        target.credit(amount);
        accounts.save(source);
        accounts.save(target);

        TransferRecord saved = transfers.save(
                new TransferRecord(idempotencyKey, fromId, toId, amount, source.getCurrency()));
        entries.save(new LedgerEntry(saved.getId(), fromId, "DEBIT", amount));
        entries.save(new LedgerEntry(saved.getId(), toId, "CREDIT", amount));
        return saved;
    }
}
