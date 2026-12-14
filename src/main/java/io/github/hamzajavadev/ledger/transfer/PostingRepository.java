package io.github.hamzajavadev.ledger.transfer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PostingRepository extends JpaRepository<Posting, UUID> {

    Page<Posting> findByAccountId(UUID accountId, Pageable pageable);
}
