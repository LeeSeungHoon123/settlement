package com.example.settlement.dto.settlement;

import com.example.settlement.domain.settlement.SettlementStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class CreatorSettlementResponse {

    private Long creatorId;
    private String creatorExternalId;
    private String creatorName;

    /** 조회 연월 (예: "2025-03") */
    private String yearMonth;

    /** 해당 월 총 판매 금액 (결제일 기준) */
    private BigDecimal totalSaleAmount;

    /** 해당 월 취소/환불 금액 (취소일 기준) */
    private BigDecimal totalRefundAmount;

    /** 순 판매 금액 = 총 판매 - 환불 */
    private BigDecimal netSaleAmount;

    /** 적용된 수수료율 (예: 0.2000) */
    private BigDecimal feeRate;

    /** 플랫폼 수수료 = 순 판매 * 수수료율 */
    private BigDecimal feeAmount;

    /** 정산 예정 금액 = 순 판매 - 수수료 */
    private BigDecimal settlementAmount;

    /** 판매 건수 (결제일 기준 해당 월) */
    private int saleCount;

    /** 취소 건수 (취소일 기준 해당 월) */
    private int cancelCount;

    /** 정산 상태 (확정 전: PENDING) */
    private SettlementStatus status;

    /** 확정된 경우 정산 내역 ID */
    private Long settlementId;
}
