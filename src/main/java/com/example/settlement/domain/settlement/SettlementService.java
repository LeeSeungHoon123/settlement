package com.example.settlement.domain.settlement;

import com.example.settlement.domain.cancel.CancelRecord;
import com.example.settlement.domain.cancel.CancelRepository;
import com.example.settlement.domain.creator.Creator;
import com.example.settlement.domain.creator.CreatorRepository;
import com.example.settlement.domain.fee.FeePolicy;
import com.example.settlement.domain.fee.FeePolicyRepository;
import com.example.settlement.domain.sale.SaleRecord;
import com.example.settlement.domain.sale.SaleRepository;
import com.example.settlement.dto.settlement.AdminSettlementResponse;
import com.example.settlement.dto.settlement.CreatorSettlementResponse;
import com.example.settlement.exception.BusinessException;
import com.example.settlement.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class SettlementService {

    private static final BigDecimal DEFAULT_FEE_RATE = new BigDecimal("0.20");

    private final SaleRepository saleRepository;
    private final CancelRepository cancelRepository;
    private final SettlementRepository settlementRepository;
    private final FeePolicyRepository feePolicyRepository;
    private final CreatorRepository creatorRepository;

    // ─────────────────────────────────────────────────────────────────────────
    // 크리에이터 월별 정산 조회
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * 크리에이터 월별 정산 계산 (실시간 계산)
     *
     * 정산 기간 기준:
     * - 판매: 결제 완료 일시 기준 해당 월 포함 여부
     * - 취소: 취소 일시 기준 해당 월 포함 여부 (판매 월과 다를 수 있음)
     *
     * 예) 케이스 5: 1월에 결제된 건이 2월에 취소 → 1월 판매 집계 + 2월 환불 집계
     */
    @Transactional(readOnly = true)
    public CreatorSettlementResponse getCreatorSettlement(Long creatorId, YearMonth yearMonth) {
        Creator creator = creatorRepository.findById(creatorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CREATOR_NOT_FOUND));

        LocalDateTime from = yearMonth.atDay(1).atStartOfDay();
        LocalDateTime to = yearMonth.atEndOfMonth().atTime(23, 59, 59);

        // 1. 해당 월 결제일 기준 판매 내역
        List<SaleRecord> sales = saleRepository.findForSettlement(creatorId, from, to);

        // 2. 해당 월 취소일 기준 환불 내역 (별도 조회)
        List<CancelRecord> cancelsInMonth = cancelRepository
                .findByCreatorIdAndCancelledAtBetween(creatorId, from, to);

        // 3. 금액 계산
        BigDecimal totalSale = sales.stream()
                .map(SaleRecord::getPaymentAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalRefund = cancelsInMonth.stream()
                .map(CancelRecord::getRefundAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netSale = totalSale.subtract(totalRefund);

        // 4. 해당 월 말일 기준 수수료율 조회 (이력 반영)
        BigDecimal feeRate = feePolicyRepository.findActiveAt(to)
                .map(FeePolicy::getFeeRate)
                .orElse(DEFAULT_FEE_RATE);

        BigDecimal feeAmount = netSale.multiply(feeRate)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal settlementAmount = netSale.subtract(feeAmount);

        // 5. 이미 확정된 정산이 있으면 상태 포함
        String uniqueKey = buildUniqueKey(creatorId, yearMonth);
        Optional<Settlement> existing = settlementRepository.findByUniqueKey(uniqueKey);

        return CreatorSettlementResponse.builder()
                .creatorId(creator.getId())
                .creatorExternalId(creator.getExternalId())
                .creatorName(creator.getName())
                .yearMonth(yearMonth.toString())
                .totalSaleAmount(totalSale)
                .totalRefundAmount(totalRefund)
                .netSaleAmount(netSale)
                .feeRate(feeRate)
                .feeAmount(feeAmount)
                .settlementAmount(settlementAmount)
                .saleCount(sales.size())
                .cancelCount(cancelsInMonth.size())
                .status(existing.map(Settlement::getStatus).orElse(SettlementStatus.PENDING))
                .settlementId(existing.map(Settlement::getId).orElse(null))
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 정산 확정 (PENDING → CONFIRMED), 중복 방지
    // ─────────────────────────────────────────────────────────────────────────

    public Settlement confirmSettlement(Long creatorId, YearMonth yearMonth) {
        String uniqueKey = buildUniqueKey(creatorId, yearMonth);

        if (settlementRepository.findByUniqueKey(uniqueKey).isPresent()) {
            throw new BusinessException(ErrorCode.SETTLEMENT_ALREADY_EXISTS);
        }

        // 현재 계산값으로 정산 확정
        CreatorSettlementResponse calc = getCreatorSettlement(creatorId, yearMonth);
        Creator creator = creatorRepository.findById(creatorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CREATOR_NOT_FOUND));

        Settlement settlement = Settlement.builder()
                .creator(creator)
                .settlementYear(yearMonth.getYear())
                .settlementMonth(yearMonth.getMonthValue())
                .totalSaleAmount(calc.getTotalSaleAmount())
                .totalRefundAmount(calc.getTotalRefundAmount())
                .netSaleAmount(calc.getNetSaleAmount())
                .feeAmount(calc.getFeeAmount())
                .settlementAmount(calc.getSettlementAmount())
                .feeRate(calc.getFeeRate())
                .build();

        return settlementRepository.save(settlement);
    }

    /**
     * 정산 상태 변경 (CONFIRMED → PAID)
     */
    public Settlement markPaid(Long settlementId) {
        Settlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SETTLEMENT_NOT_FOUND));
        settlement.markPaid();
        return settlement;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 운영자용 기간 집계
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * 기간 내 전체 크리에이터 정산 현황 집계
     * - 판매: 결제일 기준
     * - 취소: 취소일 기준
     */
    @Transactional(readOnly = true)
    public AdminSettlementResponse getAdminSettlement(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
        }

        LocalDateTime from = startDate.atStartOfDay();
        LocalDateTime to = endDate.atTime(23, 59, 59);

        // 기간 내 판매 내역 (크리에이터별 그룹핑)
        List<SaleRecord> allSales = saleRepository.findAllInPeriod(from, to);
        Map<Long, List<SaleRecord>> salesByCreator = allSales.stream()
                .collect(Collectors.groupingBy(s -> s.getCourse().getCreator().getId()));

        // 기간 내 취소 내역 (크리에이터별 그룹핑, 취소일 기준)
        List<CancelRecord> allCancels = cancelRepository
                .findAllByCreatorAndCancelledAtBetween(from, to);
        Map<Long, List<CancelRecord>> cancelsByCreator = allCancels.stream()
                .collect(Collectors.groupingBy(
                        c -> c.getSaleRecord().getCourse().getCreator().getId()
                ));

        // 집계에 등장하는 모든 크리에이터 ID 합산
        java.util.Set<Long> allCreatorIds = new java.util.HashSet<>();
        allCreatorIds.addAll(salesByCreator.keySet());
        allCreatorIds.addAll(cancelsByCreator.keySet());

        // 수수료율: 종료일 기준 적용
        BigDecimal feeRate = feePolicyRepository.findActiveAt(to)
                .map(FeePolicy::getFeeRate)
                .orElse(DEFAULT_FEE_RATE);

        List<AdminSettlementResponse.CreatorSummary> summaries = allCreatorIds.stream()
                .map(cId -> {
                    List<SaleRecord> creatorSales = salesByCreator.getOrDefault(cId, List.of());
                    List<CancelRecord> creatorCancels = cancelsByCreator.getOrDefault(cId, List.of());

                    Creator creator = creatorSales.isEmpty()
                            ? creatorCancels.get(0).getSaleRecord().getCourse().getCreator()
                            : creatorSales.get(0).getCourse().getCreator();

                    BigDecimal totalSale = creatorSales.stream()
                            .map(SaleRecord::getPaymentAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    BigDecimal totalRefund = creatorCancels.stream()
                            .map(CancelRecord::getRefundAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    BigDecimal net = totalSale.subtract(totalRefund);
                    BigDecimal fee = net.multiply(feeRate).setScale(2, RoundingMode.HALF_UP);

                    return AdminSettlementResponse.CreatorSummary.builder()
                            .creatorId(creator.getId())
                            .creatorExternalId(creator.getExternalId())
                            .creatorName(creator.getName())
                            .totalSaleAmount(totalSale)
                            .totalRefundAmount(totalRefund)
                            .netSaleAmount(net)
                            .feeAmount(fee)
                            .settlementAmount(net.subtract(fee))
                            .saleCount(creatorSales.size())
                            .cancelCount(creatorCancels.size())
                            .build();
                })
                .sorted(Comparator.comparing(AdminSettlementResponse.CreatorSummary::getCreatorId))
                .toList();

        BigDecimal grandTotal = summaries.stream()
                .map(AdminSettlementResponse.CreatorSummary::getSettlementAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return AdminSettlementResponse.builder()
                .startDate(startDate.toString())
                .endDate(endDate.toString())
                .creators(summaries)
                .grandTotal(grandTotal)
                .build();
    }

    // ── 내부 유틸 ─────────────────────────────────────────────────────────────
    private String buildUniqueKey(Long creatorId, YearMonth yearMonth) {
        return creatorId + "_" + yearMonth.getYear() + "_" + yearMonth.getMonthValue();
    }
}
