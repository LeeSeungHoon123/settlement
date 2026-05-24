package com.example.settlement.domain.settlement;

public enum SettlementStatus {
    /** 정산 계산 완료, 확정 전 */
    PENDING,
    /** 운영자 확정 완료 */
    CONFIRMED,
    /** 실제 지급 완료 */
    PAID
}
