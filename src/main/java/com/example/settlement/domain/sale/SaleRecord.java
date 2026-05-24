package com.example.settlement.domain.sale;

import com.example.settlement.domain.cancel.CancelRecord;
import com.example.settlement.domain.course.Course;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
public class SaleRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    /** 수강생 내부 PK (Long) — 외부에서 "student-1" 형태로 오면 파싱 후 저장 */
    @Column(nullable = false)
    private Long studentId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal paymentAmount;

    /** 결제 완료 일시 (KST 기준으로 그대로 저장) */
    @Column(nullable = false)
    private LocalDateTime paidAt;

    @OneToOne(mappedBy = "saleRecord", fetch = FetchType.LAZY)
    private CancelRecord cancelRecord;

    @Builder
    public SaleRecord(Course course, Long studentId,
                      BigDecimal paymentAmount, LocalDateTime paidAt) {
        this.course = course;
        this.studentId = studentId;
        this.paymentAmount = paymentAmount;
        this.paidAt = paidAt;
    }

    public boolean isCancelled() {
        return cancelRecord != null;
    }
}
