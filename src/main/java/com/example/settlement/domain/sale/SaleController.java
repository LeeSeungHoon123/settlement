package com.example.settlement.domain.sale;

import com.example.settlement.domain.creator.Creator;
import com.example.settlement.domain.creator.CreatorRepository;
import com.example.settlement.dto.sale.CancelRecordRequest;
import com.example.settlement.dto.sale.SaleRecordRequest;
import com.example.settlement.dto.sale.SaleRecordResponse;
import com.example.settlement.exception.BusinessException;
import com.example.settlement.exception.ErrorCode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sales")
public class SaleController {

    private final SaleService saleService;
    private final CreatorRepository creatorRepository;

    /**
     * 판매 내역 등록
     * POST /api/sales
     */
    @PostMapping
    public ResponseEntity<SaleRecordResponse> createSale(
            @RequestBody @Valid SaleRecordRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(saleService.registerSale(req));
    }

    /**
     * 취소 내역 등록
     * POST /api/sales/cancel
     */
    @PostMapping("/cancel")
    public ResponseEntity<SaleRecordResponse> cancelSale(
            @RequestBody @Valid CancelRecordRequest req) {
        return ResponseEntity.ok(saleService.registerCancel(req));
    }

    /**
     * 판매 내역 목록 조회 (크리에이터별, 기간 필터)
     * GET /api/sales?creatorId=creator-1&from=2025-03-01T00:00:00&to=2025-03-31T23:59:59
     *
     * @param creatorId 외부 ID ("creator-1") 또는 내부 PK 숫자
     */
    @GetMapping
    public ResponseEntity<List<SaleRecordResponse>> getSales(
            @RequestParam String creatorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        Long internalId = resolveCreatorId(creatorId);
        return ResponseEntity.ok(saleService.getSalesByCreator(internalId, from, to));
    }

    // ── 내부 유틸 ─────────────────────────────────────────
    private Long resolveCreatorId(String creatorId) {
        // "creator-1" 형태면 externalId로 조회, 숫자면 PK로 처리
        try {
            return Long.parseLong(creatorId);
        } catch (NumberFormatException e) {
            Creator creator = creatorRepository.findByExternalId(creatorId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.CREATOR_NOT_FOUND));
            return creator.getId();
        }
    }
}
