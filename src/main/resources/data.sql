-- =============================================
-- FeePolicy: 수수료율 이력 (변경 가능 구조)
-- =============================================
INSERT INTO fee_policy (fee_rate, effective_from, effective_to)
VALUES (0.2000, '2020-01-01 00:00:00', NULL);

-- =============================================
-- Creators
-- =============================================
INSERT INTO creator (external_id, name)
VALUES ('creator-1', '김강사');
INSERT INTO creator (external_id, name)
VALUES ('creator-2', '이강사');
INSERT INTO creator (external_id, name)
VALUES ('creator-3', '박강사');

-- =============================================
-- Courses
-- =============================================
INSERT INTO course (external_id, creator_id, title)
VALUES ('course-1', 1, 'Spring Boot 입문');
INSERT INTO course (external_id, creator_id, title)
VALUES ('course-2', 1, 'JPA 실전');
INSERT INTO course (external_id, creator_id, title)
VALUES ('course-3', 2, 'Kotlin 기초');
INSERT INTO course (external_id, creator_id, title)
VALUES ('course-4', 3, 'MSA 설계');

-- =============================================
-- SaleRecords (paidAt: KST 기준으로 저장)
-- =============================================
-- 케이스 1: creator-1, 정상 판매 (취소 없음)
INSERT INTO sale_record (course_id, student_id, payment_amount, paid_at)
VALUES (1, 1, 50000, '2025-03-05 10:00:00');

-- 케이스 2: creator-1, 정상 판매 (취소 없음)
INSERT INTO sale_record (course_id, student_id, payment_amount, paid_at)
VALUES (1, 2, 50000, '2025-03-15 14:30:00');

-- 케이스 3: creator-1, 전액 환불 대상 (3월 결제 → 3월 취소)
INSERT INTO sale_record (course_id, student_id, payment_amount, paid_at)
VALUES (2, 3, 80000, '2025-03-20 09:00:00');

-- 케이스 4: creator-1, 부분 환불 대상 (환불 금액 ≠ 원결제 금액)
INSERT INTO sale_record (course_id, student_id, payment_amount, paid_at)
VALUES (2, 4, 80000, '2025-03-22 11:00:00');

-- 케이스 5: creator-2, 월 경계 (1월 말 결제 → 2월 초 취소)
INSERT INTO sale_record (course_id, student_id, payment_amount, paid_at)
VALUES (3, 5, 60000, '2025-01-31 23:30:00');

-- 케이스 6: creator-2, 3월 정상 판매 (취소 없음)
INSERT INTO sale_record (course_id, student_id, payment_amount, paid_at)
VALUES (3, 6, 60000, '2025-03-10 16:00:00');

-- 케이스 7: creator-3, 2월 판매 (3월 빈 월 검증용)
INSERT INTO sale_record (course_id, student_id, payment_amount, paid_at)
VALUES (4, 7, 120000, '2025-02-14 10:00:00');

-- =============================================
-- CancelRecords
-- =============================================
-- 케이스 3: 전액 환불 (취소일 3월 기준 → 3월 정산에서 차감)
INSERT INTO cancel_record (sale_record_id, refund_amount, cancelled_at)
VALUES (3, 80000, '2025-03-25 10:00:00');

-- 케이스 4: 부분 환불 (취소일 3월 기준 → 3월 정산에서 30000 차감)
INSERT INTO cancel_record (sale_record_id, refund_amount, cancelled_at)
VALUES (4, 30000, '2025-03-27 10:00:00');

-- 케이스 5: 1월 결제 → 2월 초 취소 (취소는 2월 기준으로 집계)
INSERT INTO cancel_record (sale_record_id, refund_amount, cancelled_at)
VALUES (5, 60000, '2025-02-03 09:00:00');
