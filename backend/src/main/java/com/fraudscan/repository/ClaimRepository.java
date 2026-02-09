package com.fraudscan.repository;

import com.fraudscan.model.Claim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// TODO: replace with implementation from Task 2 once available
public interface ClaimRepository extends JpaRepository<Claim, UUID> {

    @Query("SELECT c FROM Claim c WHERE c.vin = :vin AND c.id <> :excludeId AND c.createdAt >= :since")
    List<Claim> findDuplicateVinClaims(
        @Param("vin") String vin,
        @Param("excludeId") UUID excludeId,
        @Param("since") Instant since
    );
}
