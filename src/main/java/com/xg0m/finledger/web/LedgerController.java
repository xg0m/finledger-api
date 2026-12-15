package com.xg0m.finledger.web;

import com.xg0m.finledger.domain.Account;
import com.xg0m.finledger.domain.LedgerEntry;
import com.xg0m.finledger.domain.TransferRecord;
import com.xg0m.finledger.service.LedgerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class LedgerController {
    private final LedgerService ledger;

    public LedgerController(LedgerService ledger) {
        this.ledger = ledger;
    }

    public record CreateAccountRequest(
            @NotBlank String ownerName,
            @NotBlank @Size(min = 3, max = 3) String currency,
            @NotNull @DecimalMin("0.00") BigDecimal initialBalance) {}

    public record TransferRequest(
            @NotBlank String idempotencyKey,
            @NotNull UUID fromAccountId,
            @NotNull UUID toAccountId,
            @NotNull @DecimalMin("0.01") BigDecimal amount) {}

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "finledger-api");
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public Account createAccount(@Valid @RequestBody CreateAccountRequest req) {
        return ledger.createAccount(req.ownerName(), req.currency(), req.initialBalance());
    }

    @GetMapping("/accounts/{id}")
    public Account getAccount(@PathVariable UUID id) {
        return ledger.getAccount(id);
    }

    @GetMapping("/accounts/{id}/entries")
    public List<LedgerEntry> getEntries(@PathVariable UUID id) {
        return ledger.getEntries(id);
    }

    @PostMapping("/transfers")
    public TransferRecord executeTransfer(@Valid @RequestBody TransferRequest req) {
        return ledger.transfer(req.idempotencyKey(), req.fromAccountId(), req.toAccountId(), req.amount());
    }
}
