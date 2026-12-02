package com.stitchflow.backend.repository;

import com.stitchflow.backend.model.AlterationQuote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AlterationQuoteRepository extends JpaRepository<AlterationQuote, Long> {
    Optional<AlterationQuote> findByRequest_Id(Long requestId);
    boolean existsByRequest_Id(Long requestId);
}
