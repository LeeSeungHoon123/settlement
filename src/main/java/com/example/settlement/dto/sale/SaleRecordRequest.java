package com.example.settlement.dto.sale;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
public class SaleRecordRequest {

    /** 강의 외부 ID (예: "course-1") */
    @NotBlank(message = "강의 ID는 필수입니다.")
    private String courseId;

    /** 수강생 외부 ID (예: "student-1") — 숫자 부분만 파싱하여 저장 */
    @NotBlank(message = "수강생 ID는 필수입니다.")
    private String studentId;

    @NotNull(message = "결제 금액은 필수입니다.")
    @Positive(message = "결제 금액은 0보다 커야 합니다.")
    private BigDecimal amount;

    @NotNull(message = "결제 일시는 필수입니다.")
    private LocalDateTime paidAt;
}
