package com.example.settlement.domain.fee;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 수수료율 이력 관리
 * - 현재는 20% 고정이지만, 변경 시 새 레코드를 추가하고 기존 레코드의 effectiveTo를 설정
 * - 과거 정산은 당시 effectiveFrom ~ effectiveTo 범위의 수수료율이 자동 적용
 */
@Entity
@Getter
@NoArgsConstructor
public class FeePolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 수수료율 (예: 0.2000 = 20%) */
    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal feeRate;

    /** 적용 시작 일시 */
    @Column(nullable = false)
    private LocalDateTime effectiveFrom;

    /** 적용 종료 일시 (null = 현재 적용 중) */
    private LocalDateTime effectiveTo;

    @Builder
    public FeePolicy(BigDecimal feeRate, LocalDateTime effectiveFrom) {
        this.feeRate = feeRate;
        this.effectiveFrom = effectiveFrom;
    }

    public void terminate(LocalDateTime endAt) {
        this.effectiveTo = endAt;
    }
}
