package com.stitchflow.backend.repository;

import com.stitchflow.backend.model.AlterationOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AlterationOrderRepository extends JpaRepository<AlterationOrder, Long> {
    Optional<AlterationOrder> findByRequest_Id(Long requestId);
    boolean existsByRequest_Id(Long requestId);
}
