package com.example.settlement.domain.settlement;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    Optional<Settlement> findByUniqueKey(String uniqueKey);

    @Query("""
        SELECT s FROM Settlement s
        JOIN FETCH s.creator
        WHERE s.settlementYear = :year AND s.settlementMonth = :month
    """)
    List<Settlement> findAllByYearAndMonth(@Param("year") int year, @Param("month") int month);
}
