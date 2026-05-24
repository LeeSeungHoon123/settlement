package com.example.settlement;

import com.example.settlement.domain.creator.CreatorRepository;
import com.example.settlement.domain.settlement.SettlementService;
import com.example.settlement.dto.settlement.AdminSettlementResponse;
import com.example.settlement.dto.settlement.CreatorSettlementResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class SettlementServiceTest {

    @Autowired SettlementService settlementService;
    @Autowired CreatorRepository creatorRepository;

    private Long creatorInternalId(String externalId) {
        return creatorRepository.findByExternalId(externalId).orElseThrow().getId();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // creator-1, 2025-03
    // 판매: sale-1(50000) + sale-2(50000) + sale-3(80000) + sale-4(80000) = 260000
    // 환불: cancel-3(80000, 3월 취소) + cancel-4(30000, 3월 취소) = 110000
    // 순매출: 150000 / 수수료: 30000 / 정산: 120000
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("creator-1, 2025-03 정산 계산 검증")
    void creator1_march_settlement() {
        Long id = creatorInternalId("creator-1");
        CreatorSettlementResponse res = settlementService.getCreatorSettlement(id, YearMonth.of(2025, 3));

        assertThat(res.getTotalSaleAmount()).isEqualByComparingTo(new BigDecimal("260000"));
        assertThat(res.getTotalRefundAmount()).isEqualByComparingTo(new BigDecimal("110000"));
        assertThat(res.getNetSaleAmount()).isEqualByComparingTo(new BigDecimal("150000"));
        assertThat(res.getFeeAmount()).isEqualByComparingTo(new BigDecimal("30000.00"));
        assertThat(res.getSettlementAmount()).isEqualByComparingTo(new BigDecimal("120000.00"));
        assertThat(res.getSaleCount()).isEqualTo(4);
        assertThat(res.getCancelCount()).isEqualTo(2);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // creator-2, 2025-01
    // 판매: sale-5(60000, 1월 31일) = 60000 (결제일 기준)
    // 환불: 없음 (취소는 2월에 발생)
    // 정산: 60000 * 0.8 = 48000
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("creator-2, 2025-01 정산 - 취소는 2월이므로 1월에 미포함")
    void creator2_january_settlement() {
        Long id = creatorInternalId("creator-2");
        CreatorSettlementResponse res = settlementService.getCreatorSettlement(id, YearMonth.of(2025, 1));

        assertThat(res.getTotalSaleAmount()).isEqualByComparingTo(new BigDecimal("60000"));
        assertThat(res.getTotalRefundAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(res.getSettlementAmount()).isEqualByComparingTo(new BigDecimal("48000.00"));
        assertThat(res.getSaleCount()).isEqualTo(1);
        assertThat(res.getCancelCount()).isEqualTo(0);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // creator-2, 2025-02
    // 판매: 없음 (결제일 기준 2월 판매 없음)
    // 환불: cancel-5(60000, 2월 3일 취소) → 차감
    // 순매출: -60000 (음수 케이스)
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("creator-2, 2025-02 정산 - 음수 순매출 케이스 (월 경계)")
    void creator2_february_settlement() {
        Long id = creatorInternalId("creator-2");
        CreatorSettlementResponse res = settlementService.getCreatorSettlement(id, YearMonth.of(2025, 2));

        assertThat(res.getTotalSaleAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(res.getTotalRefundAmount()).isEqualByComparingTo(new BigDecimal("60000"));
        assertThat(res.getNetSaleAmount()).isEqualByComparingTo(new BigDecimal("-60000"));
        assertThat(res.getSaleCount()).isEqualTo(0);
        assertThat(res.getCancelCount()).isEqualTo(1);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // creator-2, 2025-03
    // 판매: sale-6(60000) = 60000
    // 환불: 없음 (케이스5 취소는 2월)
    // 정산: 48000
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("creator-2, 2025-03 정산 - 취소 미포함")
    void creator2_march_settlement() {
        Long id = creatorInternalId("creator-2");
        CreatorSettlementResponse res = settlementService.getCreatorSettlement(id, YearMonth.of(2025, 3));

        assertThat(res.getTotalSaleAmount()).isEqualByComparingTo(new BigDecimal("60000"));
        assertThat(res.getTotalRefundAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(res.getSettlementAmount()).isEqualByComparingTo(new BigDecimal("48000.00"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // creator-3, 2025-03
    // 판매: 없음 (sale-7은 2월) → 빈 응답 정상 처리
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("creator-3, 2025-03 정산 - 빈 월 조회")
    void creator3_march_empty_settlement() {
        Long id = creatorInternalId("creator-3");
        CreatorSettlementResponse res = settlementService.getCreatorSettlement(id, YearMonth.of(2025, 3));

        assertThat(res.getTotalSaleAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(res.getTotalRefundAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(res.getSettlementAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(res.getSaleCount()).isEqualTo(0);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 운영자 집계: 2025-03-01 ~ 2025-03-31
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    @DisplayName("운영자 집계 - 2025년 3월 전체")
    void admin_march_settlement() {
        AdminSettlementResponse res = settlementService.getAdminSettlement(
                LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 31));

        assertThat(res.getCreators()).isNotEmpty();

        // grandTotal은 creator-1(120000) + creator-2(48000) 이상
        assertThat(res.getGrandTotal()).isGreaterThan(BigDecimal.ZERO);
    }
}
