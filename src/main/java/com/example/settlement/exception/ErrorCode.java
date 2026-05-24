package com.example.settlement.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    CREATOR_NOT_FOUND(404, "크리에이터를 찾을 수 없습니다."),
    COURSE_NOT_FOUND(404, "강의를 찾을 수 없습니다."),
    SALE_NOT_FOUND(404, "판매 내역을 찾을 수 없습니다."),
    SETTLEMENT_NOT_FOUND(404, "정산 내역을 찾을 수 없습니다."),

    ALREADY_CANCELLED(400, "이미 취소된 판매 내역입니다."),
    INVALID_REFUND_AMOUNT(400, "환불 금액이 결제 금액을 초과할 수 없습니다."),
    INVALID_DATE_RANGE(400, "종료일은 시작일보다 이후여야 합니다."),
    INVALID_STATUS_TRANSITION(400, "현재 상태에서 허용되지 않는 상태 전환입니다."),

    SETTLEMENT_ALREADY_EXISTS(409, "해당 기간의 정산이 이미 존재합니다.");

    private final int status;
    private final String message;
}
