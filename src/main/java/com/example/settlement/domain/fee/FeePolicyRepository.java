package com.example.settlement.domain.fee;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface FeePolicyRepository extends JpaRepository<FeePolicy, Long> {

    /**
     * 특정 시점에 적용되던 수수료율 조회
     * effectiveFrom <= at AND (effectiveTo IS NULL OR effectiveTo > at)
     */
    @Query("""
        SELECT f FROM FeePolicy f
        WHERE f.effectiveFrom <= :at
          AND (f.effectiveTo IS NULL OR f.effectiveTo > :at)
        ORDER BY f.effectiveFrom DESC
    """)
    Optional<FeePolicy> findActiveAt(@Param("at") LocalDateTime at);
}
