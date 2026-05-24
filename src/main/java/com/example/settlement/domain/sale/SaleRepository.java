package com.example.settlement.domain.sale;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SaleRepository extends JpaRepository<SaleRecord, Long> {

    /**
     * 크리에이터별 + 기간 필터 목록 조회 (결제일 기준)
     */
    @Query("""
        SELECT s FROM SaleRecord s
        JOIN FETCH s.course c
        JOIN FETCH c.creator cr
        LEFT JOIN FETCH s.cancelRecord
        WHERE cr.id = :creatorId
          AND s.paidAt BETWEEN :from AND :to
        ORDER BY s.paidAt DESC
    """)
    List<SaleRecord> findByCreatorIdAndPeriod(
            @Param("creatorId") Long creatorId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    /**
     * 정산 계산용: 해당 월 결제된 판매 내역 (취소 포함, 결제일 기준)
     */
    @Query("""
        SELECT s FROM SaleRecord s
        JOIN FETCH s.course c
        JOIN FETCH c.creator cr
        LEFT JOIN FETCH s.cancelRecord
        WHERE cr.id = :creatorId
          AND s.paidAt BETWEEN :from AND :to
    """)
    List<SaleRecord> findForSettlement(
            @Param("creatorId") Long creatorId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    /**
     * 운영자용: 기간 내 전체 판매 내역 (결제일 기준)
     */
    @Query("""
        SELECT s FROM SaleRecord s
        JOIN FETCH s.course c
        JOIN FETCH c.creator cr
        LEFT JOIN FETCH s.cancelRecord
        WHERE s.paidAt BETWEEN :from AND :to
    """)
    List<SaleRecord> findAllInPeriod(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
}
