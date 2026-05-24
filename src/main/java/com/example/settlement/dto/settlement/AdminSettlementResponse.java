package com.example.settlement.dto.settlement;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class AdminSettlementResponse {

    private String startDate;
    private String endDate;

    /** 크리에이터별 정산 예정 금액 목록 */
    private List<CreatorSummary> creators;

    /** 전체 합계 */
    private BigDecimal grandTotal;

    @Getter
    @Builder
    public static class CreatorSummary {
        private Long creatorId;
        private String creatorExternalId;
        private String creatorName;
        private BigDecimal totalSaleAmount;
        private BigDecimal totalRefundAmount;
        private BigDecimal netSaleAmount;
        private BigDecimal feeAmount;
        private BigDecimal settlementAmount;
        private int saleCount;
        private int cancelCount;
    }
}
