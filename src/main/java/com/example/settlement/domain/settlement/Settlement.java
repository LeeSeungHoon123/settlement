package com.example.settlement.domain.settlement;

import com.example.settlement.domain.creator.Creator;
import com.example.settlement.exception.BusinessException;
import com.example.settlement.exception.ErrorCode;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 확정된 정산 내역
 * - PENDING → CONFIRMED → PAID 상태 관리
 * - uniqueKey로 동일 기간 중복 정산 방지
 */
@Entity
@Getter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 정산 내역에는 여러 크리에이터가 들어갈 수 있다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", nullable = false)
    private Creator creator;

    @Column(nullable = false)
    private int settlementYear;

    @Column(nullable = false)
    private int settlementMonth;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalSaleAmount;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalRefundAmount;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal netSaleAmount;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal feeAmount;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal settlementAmount;

    /** 정산 당시 적용된 수수료율 스냅샷 (이력 보존) */
    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal feeRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SettlementStatus status;

    /**
     * 중복 정산 방지용 유니크 키
     * 형식: "{creatorId}_{year}_{month}" (예: "1_2025_3")
     */
    @Column(nullable = false, unique = true)
    private String uniqueKey;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    @Builder
    public Settlement(Creator creator, int settlementYear, int settlementMonth,
                      BigDecimal totalSaleAmount, BigDecimal totalRefundAmount,
                      BigDecimal netSaleAmount, BigDecimal feeAmount,
                      BigDecimal settlementAmount, BigDecimal feeRate) {
        this.creator = creator;
        this.settlementYear = settlementYear;
        this.settlementMonth = settlementMonth;
        this.totalSaleAmount = totalSaleAmount;
        this.totalRefundAmount = totalRefundAmount;
        this.netSaleAmount = netSaleAmount;
        this.feeAmount = feeAmount;
        this.settlementAmount = settlementAmount;
        this.feeRate = feeRate;
        this.status = SettlementStatus.PENDING;
        this.uniqueKey = creator.getId() + "_" + settlementYear + "_" + settlementMonth;
    }

    public void markPaid() {
        if (this.status != SettlementStatus.CONFIRMED) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION);
        }
        this.status = SettlementStatus.PAID;
    }
}
