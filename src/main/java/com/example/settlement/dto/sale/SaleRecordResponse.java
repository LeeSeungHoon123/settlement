package com.example.settlement.dto.sale;

import com.example.settlement.domain.sale.SaleRecord;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class SaleRecordResponse {

    private Long saleRecordId;
    private Long courseId;
    private String courseExternalId;
    private String courseTitle;
    private Long creatorId;
    private String creatorExternalId;
    private String creatorName;
    private Long studentId;
    private BigDecimal paymentAmount;
    private LocalDateTime paidAt;
    private boolean cancelled;
    private BigDecimal refundAmount;
    private LocalDateTime cancelledAt;

    public static SaleRecordResponse from(SaleRecord s) {
        SaleRecordResponseBuilder b = SaleRecordResponse.builder()
                .saleRecordId(s.getId())
                .courseId(s.getCourse().getId())
                .courseExternalId(s.getCourse().getExternalId())
                .courseTitle(s.getCourse().getTitle())
                .creatorId(s.getCourse().getCreator().getId())
                .creatorExternalId(s.getCourse().getCreator().getExternalId())
                .creatorName(s.getCourse().getCreator().getName())
                .studentId(s.getStudentId())
                .paymentAmount(s.getPaymentAmount())
                .paidAt(s.getPaidAt())
                .cancelled(s.isCancelled());

        if (s.isCancelled()) {
            b.refundAmount(s.getCancelRecord().getRefundAmount())
             .cancelledAt(s.getCancelRecord().getCancelledAt());
        }
        return b.build();
    }
}
