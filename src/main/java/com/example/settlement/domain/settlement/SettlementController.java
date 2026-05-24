package com.example.settlement.domain.settlement;

import com.example.settlement.domain.creator.Creator;
import com.example.settlement.domain.creator.CreatorRepository;
import com.example.settlement.dto.settlement.AdminSettlementResponse;
import com.example.settlement.dto.settlement.CreatorSettlementResponse;
import com.example.settlement.exception.BusinessException;
import com.example.settlement.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/settlements")
public class SettlementController {

    private final SettlementService settlementService;
//    private final ExcelExportService excelExportService;
    private final CreatorRepository creatorRepository;

    /**
     * 크리에이터 월별 정산 조회
     * GET /api/settlements/creator/{creatorId}?yearMonth=2025-03
     *
     * @param creatorId "creator-1" 또는 내부 PK 숫자
     * @param yearMonth "2025-03" 형식
     */
    @GetMapping("/creator/{creatorId}")
    public ResponseEntity<CreatorSettlementResponse> getCreatorSettlement(
            @PathVariable String creatorId,
            @RequestParam String yearMonth) {

        Long internalId = resolveCreatorId(creatorId);
        YearMonth ym = YearMonth.parse(yearMonth);
        return ResponseEntity.ok(settlementService.getCreatorSettlement(internalId, ym));
    }

    /**
     * 정산 확정 (PENDING → CONFIRMED), 중복 방지
     * POST /api/settlements/creator/{creatorId}/confirm?yearMonth=2025-03
     */
    @PostMapping("/creator/{creatorId}/confirm")
    public ResponseEntity<Void> confirmSettlement(
            @PathVariable String creatorId,
            @RequestParam String yearMonth) {

        Long internalId = resolveCreatorId(creatorId);
        settlementService.confirmSettlement(internalId, YearMonth.parse(yearMonth));
        return ResponseEntity.ok().build();
    }

    /**
     * 정산 지급 완료 처리 (CONFIRMED → PAID)
     * POST /api/settlements/{settlementId}/paid
     */
    @PostMapping("/{settlementId}/paid")
    public ResponseEntity<Void> markPaid(@PathVariable Long settlementId) {
        settlementService.markPaid(settlementId);
        return ResponseEntity.ok().build();
    }

    /**
     * 운영자용 기간 집계
     * GET /api/settlements/admin?startDate=2025-03-01&endDate=2025-03-31
     */
    @GetMapping("/admin")
    public ResponseEntity<AdminSettlementResponse> getAdminSettlement(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        return ResponseEntity.ok(settlementService.getAdminSettlement(startDate, endDate));
    }

    /**
     * 정산 내역 엑셀 다운로드 (가산점)
     * GET /api/settlements/admin/export?startDate=2025-03-01&endDate=2025-03-31
     */
//    @GetMapping("/admin/export")
//    public ResponseEntity<byte[]> exportExcel(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate)
//            throws IOException {
//
//        byte[] excel = excelExportService.exportAdminSettlement(startDate, endDate);
//        String filename = "settlement_" + startDate + "_" + endDate + ".xlsx";
//
//        return ResponseEntity.ok()
//                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
//                .contentType(MediaType.parseMediaType(
//                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
//                .body(excel);
//    }

    // ── 내부 유틸 ─────────────────────────────────────────
    private Long resolveCreatorId(String creatorId) {
        try {
            return Long.parseLong(creatorId);
        } catch (NumberFormatException e) {
            Creator creator = creatorRepository.findByExternalId(creatorId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.CREATOR_NOT_FOUND));
            return creator.getId();
        }
    }
}
