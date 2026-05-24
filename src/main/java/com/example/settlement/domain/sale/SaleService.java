package com.example.settlement.domain.sale;

import com.example.settlement.domain.cancel.CancelRecord;
import com.example.settlement.domain.cancel.CancelRepository;
import com.example.settlement.domain.course.Course;
import com.example.settlement.domain.course.CourseRepository;
import com.example.settlement.dto.sale.CancelRecordRequest;
import com.example.settlement.dto.sale.SaleRecordRequest;
import com.example.settlement.dto.sale.SaleRecordResponse;
import com.example.settlement.exception.BusinessException;
import com.example.settlement.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SaleService {

    private final SaleRepository saleRepository;
    private final CancelRepository cancelRepository;
    private final CourseRepository courseRepository;

    /**
     * 판매 내역 등록
     * courseId: "course-1" 형태의 외부 ID
     * studentId: "student-1" 형태 → 숫자 파싱하여 Long으로 저장
     */
    public SaleRecordResponse registerSale(SaleRecordRequest req) {
        Course course = courseRepository.findByExternalId(req.getCourseId())
                .orElseThrow(() -> new BusinessException(ErrorCode.COURSE_NOT_FOUND));

        Long studentId = parseStudentId(req.getStudentId());

        SaleRecord sale = SaleRecord.builder()
                .course(course)
                .studentId(studentId)
                .paymentAmount(req.getAmount())
                .paidAt(req.getPaidAt())
                .build();

        return SaleRecordResponse.from(saleRepository.save(sale));
    }

    /**
     * 취소 내역 등록
     * - 동일 판매 건에 대한 중복 취소 방지
     * - 환불 금액이 결제 금액 초과 불가
     */
    public SaleRecordResponse registerCancel(CancelRecordRequest req) {
        SaleRecord sale = saleRepository.findById(req.getSaleRecordId())
                .orElseThrow(() -> new BusinessException(ErrorCode.SALE_NOT_FOUND));

        if (cancelRepository.existsBySaleRecordId(sale.getId())) {
            throw new BusinessException(ErrorCode.ALREADY_CANCELLED);
        }

        if (req.getRefundAmount().compareTo(sale.getPaymentAmount()) > 0) {
            throw new BusinessException(ErrorCode.INVALID_REFUND_AMOUNT);
        }

        CancelRecord cancel = CancelRecord.builder()
                .saleRecord(sale)
                .refundAmount(req.getRefundAmount())
                .cancelledAt(req.getCancelledAt())
                .build();
        cancelRepository.save(cancel);

        // 영속성 컨텍스트 반영 후 재조회
        saleRepository.flush();
        SaleRecord updated = saleRepository.findById(sale.getId()).orElseThrow();
        return SaleRecordResponse.from(updated);
    }

    /**
     * 판매 내역 목록 조회 (크리에이터별, 기간 필터)
     * creatorExternalId: "creator-1" 형태
     */
    @Transactional(readOnly = true)
    public List<SaleRecordResponse> getSalesByCreator(Long creatorId,
                                                       LocalDateTime from,
                                                       LocalDateTime to) {
        return saleRepository.findByCreatorIdAndPeriod(creatorId, from, to)
                .stream()
                .map(SaleRecordResponse::from)
                .toList();
    }

    // ── 내부 유틸 ─────────────────────────────────────────
    private Long parseStudentId(String studentId) {
        // "student-1" → 1L, 순수 숫자면 그대로 파싱
        try {
            if (studentId.contains("-")) {
                return Long.parseLong(studentId.substring(studentId.lastIndexOf('-') + 1));
            }
            return Long.parseLong(studentId);
        } catch (NumberFormatException e) {
            throw new BusinessException(ErrorCode.SALE_NOT_FOUND); // 재사용 or 별도 에러코드
        }
    }
}
