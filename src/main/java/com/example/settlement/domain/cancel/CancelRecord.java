package com.example.settlement.domain.cancel;

import com.example.settlement.domain.sale.SaleRecord;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
public class CancelRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_record_id", nullable = false, unique = true)
    private SaleRecord saleRecord;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal refundAmount;

    /** 취소 일시 (KST 기준) — 정산 집계 시 취소일 기준으로 해당 월에 차감 */
    @Column(nullable = false)
    private LocalDateTime cancelledAt;

    @Builder
    public CancelRecord(SaleRecord saleRecord, BigDecimal refundAmount, LocalDateTime cancelledAt) {
        this.saleRecord = saleRecord;
        this.refundAmount = refundAmount;
        this.cancelledAt = cancelledAt;
    }
}
