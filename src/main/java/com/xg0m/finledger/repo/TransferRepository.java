package com.xg0m.finledger.repo;

import com.xg0m.finledger.domain.TransferRecord;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransferRepository extends JpaRepository<TransferRecord, UUID> {
    Optional<TransferRecord> findByIdempotencyKey(String idempotencyKey);
}
