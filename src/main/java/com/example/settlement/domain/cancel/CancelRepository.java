package com.example.settlement.domain.cancel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface CancelRepository extends JpaRepository<CancelRecord, Long> {

    boolean existsBySaleRecordId(Long saleRecordId);

    /**
     * 취소일 기준으로 특정 기간 내 취소 건 조회
     * 정산 시 "취소는 취소 일시 기준" 원칙 적용
     */
    @Query("""
        SELECT c FROM CancelRecord c
        JOIN FETCH c.saleRecord s
        JOIN FETCH s.course co
        JOIN FETCH co.creator cr
        WHERE c.cancelledAt BETWEEN :from AND :to
    """)
    List<CancelRecord> findAllByCreatorAndCancelledAtBetween(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    /**
     * 특정 크리에이터의 취소일 기준 취소 건 조회
     */
    @Query("""
        SELECT c FROM CancelRecord c
        JOIN FETCH c.saleRecord s
        JOIN FETCH s.course co
        JOIN FETCH co.creator cr
        WHERE cr.id = :creatorId
          AND c.cancelledAt BETWEEN :from AND :to
    """)
    List<CancelRecord> findByCreatorIdAndCancelledAtBetween(
            @Param("creatorId") Long creatorId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
}
