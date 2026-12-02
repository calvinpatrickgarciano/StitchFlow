package com.stitchflow.backend.repository;

import com.stitchflow.backend.model.AlterationRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AlterationRequestRepository extends JpaRepository<AlterationRequest, Long> {
    List<AlterationRequest> findByCustomer_IdOrderByCreatedAtDesc(Long customerId);
    Optional<AlterationRequest> findByIdAndCustomer_Id(Long id, Long customerId);
    List<AlterationRequest> findAllByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from AlterationRequest request where request.id = :id")
    Optional<AlterationRequest> findByIdForUpdate(@Param("id") Long id);
}
