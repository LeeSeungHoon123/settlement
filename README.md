# 크리에이터 정산 API

강의 플랫폼에서 크리에이터의 판매 내역을 기반으로 월별 정산을 계산하고 관리하는 REST API입니다.

---

## 프로젝트 개요

크리에이터는 강의를 개설하고 수강생에게 판매합니다. 플랫폼은 판매 금액에서 수수료를 제하고 크리에이터에게 정산합니다. 이 API는 판매/취소 내역 등록, 월별 정산 금액 계산, 정산 확정 상태 관리, 운영자용 집계를 제공합니다.

---

## 기술 스택

| 항목 | 선택                          |
|------|-----------------------------|
| Language | Java 17                     |
| Framework | Spring Boot 4.0.6           |
| ORM | Spring Data JPA (Hibernate) |
| Database | H2 (인메모리, 개발/테스트용)          |
| Validation | Spring Validation (jakarta) |
| Build | Gradle                      |
| Test | JUnit 5 + Spring Boot Test  |

---

## 실행 방법

### 사전 요구사항

- Java 17 이상
- Gradle (또는 프로젝트 내 `./gradlew` 사용)

### 빌드 및 실행

```bash
# 프로젝트 루트에서
./gradlew bootRun
```

서버가 `http://localhost:8080`에서 실행됩니다.

### H2 콘솔 접근

애플리케이션 실행 후 브라우저에서 접근 가능합니다.

```
URL:      http://localhost:8080/h2-console
JDBC URL: jdbc:h2:mem:settlementdb
Username: sa
Password: (없음)
```

### 초기 데이터

`src/main/resources/data.sql`이 애플리케이션 시작 시 자동 실행됩니다. 아래 데이터가 삽입됩니다.

- 크리에이터 3명 (`creator-1`, `creator-2`, `creator-3`)
- 강의 4개 (`course-1` ~ `course-4`)
- 판매 내역 7건, 취소 내역 3건 (월 경계 케이스 포함)
- 수수료율 이력 1건 (20%, 2020-01-01~)

---

## 요구사항 해석 및 가정

### 정산 기간 기준

> 결제 완료 일시 기준 (취소는 취소 일시 기준), KST 기준 월 1일 00:00:00 ~ 말일 23:59:59

- **판매**는 `paid_at` 기준으로 해당 월에 포함 여부를 판단합니다.
- **취소/환불**은 `cancelled_at` 기준으로 독립적으로 집계합니다.
- 따라서 1월에 결제된 건이 2월에 취소되면, 1월 정산에는 판매만, 2월 정산에는 환불만 반영됩니다.
- 이 결과로 특정 월의 순 판매 금액이 음수(-값)가 될 수 있으며, 이는 정상적인 결과로 처리합니다.

### ID 형식

샘플 데이터의 `"creator-1"`, `"course-1"` 등 문자열 ID는 `external_id` 컬럼으로 별도 저장합니다. 내부적으로는 `Long` PK를 사용하고, API에서는 두 형식을 모두 허용합니다.

### 수강생 ID

수강생(`student`)은 별도 엔티티 없이 `student_id`(Long)만 저장합니다. 요청 시 `"student-1"` 형태로 오면 숫자 부분을 파싱해 저장합니다.

### 수수료율

현재 20% 고정이지만, `FeePolicy` 이력 테이블을 통해 추후 변경 가능하도록 설계했습니다. 정산 시점의 월 말일을 기준으로 당시 유효한 수수료율을 자동 적용합니다.

---

## 설계 결정과 이유

### external_id / 내부 PK 분리

샘플 데이터가 `"creator-1"` 형태의 문자열 ID를 사용합니다. 이를 PK로 쓰면 JPA 연관관계와 인덱스 설계가 복잡해지므로, 내부 PK는 `Long`으로 유지하고 `external_id`를 별도 `unique` 컬럼으로 추가했습니다. API 레이어에서 두 형식을 모두 수용합니다.

### 취소는 취소일 기준, 판매는 결제일 기준 분리 조회

단순히 `SaleRecord`에 `cancelledAt`을 조인하는 방식이면 "취소 발생 월" 기준 집계가 불가능합니다. `CancelRecord`를 독립 엔티티로 분리하고, 정산 시 판매와 취소를 별도 쿼리로 조회한 뒤 합산하는 방식을 선택했습니다.

### FeePolicy 이력 관리

요구사항에서 "수수료율 변경 이력 관리"를 가산점 항목으로 명시했습니다. `effectiveFrom` ~ `effectiveTo` 범위로 수수료율을 관리하며, 특정 시점에 유효한 수수료율을 조회하는 쿼리로 과거 정산의 당시 수수료율을 재현할 수 있습니다.

### Settlement 엔티티 (정산 확정 스냅샷)

`PENDING → CONFIRMED → PAID` 상태 전환을 지원합니다. 확정 시점의 계산 결과를 스냅샷으로 저장하므로, 이후 판매/취소 데이터가 변경되어도 확정된 정산 금액은 변하지 않습니다. `unique_key` 컬럼(`creatorId_year_month`)으로 동일 기간 중복 정산을 DB 레벨에서 방지합니다.

### 음수 순매출 허용

월 경계 케이스(1월 결제 → 2월 취소)에서 2월 기준으로 환불만 발생해 순매출이 음수가 될 수 있습니다. 이를 비정상 상태로 처리하지 않고, 그대로 응답으로 반환합니다. 운영자가 직접 확인하고 판단할 수 있도록 설계했습니다.

---

## 미구현 / 제약사항

- 실제 결제 시스템 연동 없음 (API로 직접 데이터 삽입)
- 인증/인가 없음 (크리에이터/운영자 구분은 API 경로로만 구분)
- H2 인메모리 DB 사용으로 재시작 시 데이터 초기화 (`ddl-auto: create-drop`)
- 수강생은 별도 엔티티 없이 ID만 저장

---

## AI 활용 범위

이 프로젝트는 Claude(Anthropic)의 도움을 받아 작성되었습니다.

| 영역 | AI 활용 내용 |
|------|-------------|
| 엔티티 / Repository | 초안 코드 생성 및 JPQL 쿼리 작성 |
| 정산 로직 | 판매/취소 분리 집계 방식 및 수수료 계산 로직 |
| data.sql | 샘플 데이터 SQL 변환 (JSON → INSERT 문) |
| 예외 처리 구조 | ErrorCode enum + GlobalExceptionHandler 패턴 |
| README / 테스트 | 문서 초안 및 검증 케이스 도출 |

AI가 제안한 코드를 직접 검토하고, 요구사항에 맞게 수정·보완하는 과정을 거쳤습니다.

---

## API 목록 및 예시

### 판매 내역 관리

#### 판매 내역 등록

```
POST /api/sales
Content-Type: application/json

{
  "courseId": "course-1",
  "studentId": "student-10",
  "amount": 50000,
  "paidAt": "2025-03-05T10:00:00"
}
```

```json
// 응답 201 Created
{
  "saleRecordId": 1,
  "courseId": 1,
  "courseExternalId": "course-1",
  "courseTitle": "Spring Boot 입문",
  "creatorId": 1,
  "creatorExternalId": "creator-1",
  "creatorName": "김강사",
  "studentId": 10,
  "paymentAmount": 50000,
  "paidAt": "2025-03-05T10:00:00",
  "cancelled": false
}
```

#### 취소 내역 등록

```
POST /api/sales/cancel
Content-Type: application/json

{
  "saleRecordId": 3,
  "refundAmount": 80000,
  "cancelledAt": "2025-03-25T10:00:00"
}
```

#### 판매 내역 목록 조회

```
GET /api/sales?creatorId=creator-1&from=2025-03-01T00:00:00&to=2025-03-31T23:59:59
```

---

### 정산 계산 API

#### 크리에이터 월별 정산 조회

```
GET /api/settlements/creator/creator-1?yearMonth=2025-03
```

```json
// 응답 200 OK
{
  "creatorId": 1,
  "creatorExternalId": "creator-1",
  "creatorName": "김강사",
  "yearMonth": "2025-03",
  "totalSaleAmount": 260000,
  "totalRefundAmount": 110000,
  "netSaleAmount": 150000,
  "feeRate": 0.2000,
  "feeAmount": 30000.00,
  "settlementAmount": 120000.00,
  "saleCount": 4,
  "cancelCount": 2,
  "status": "PENDING",
  "settlementId": null
}
```

> **검증 케이스 (샘플 데이터 기준)**
>
> | 크리에이터 | 연월 | 총판매 | 환불 | 정산예정액 | 비고 |
> |-----------|------|--------|------|-----------|------|
> | creator-1 | 2025-03 | 260,000 | 110,000 | 120,000 | 전액/부분 환불 포함 |
> | creator-2 | 2025-01 | 60,000 | 0 | 48,000 | 취소는 2월이라 미포함 |
> | creator-2 | 2025-02 | 0 | 60,000 | -48,000 | 음수 순매출 케이스 |
> | creator-2 | 2025-03 | 60,000 | 0 | 48,000 | 정상 |
> | creator-3 | 2025-03 | 0 | 0 | 0 | 빈 월 |

#### 정산 확정 (PENDING → CONFIRMED)

```
POST /api/settlements/creator/creator-1/confirm?yearMonth=2025-03
```

동일 기간에 재요청하면 `409 Conflict`가 반환됩니다.

#### 지급 완료 처리 (CONFIRMED → PAID)

```
POST /api/settlements/{settlementId}/paid
```

---

### 운영자 집계 API

#### 기간 내 전체 정산 현황

```
GET /api/settlements/admin?startDate=2025-03-01&endDate=2025-03-31
```

```json
// 응답 200 OK
{
  "startDate": "2025-03-01",
  "endDate": "2025-03-31",
  "creators": [
    {
      "creatorId": 1,
      "creatorExternalId": "creator-1",
      "creatorName": "김강사",
      "totalSaleAmount": 260000,
      "totalRefundAmount": 110000,
      "netSaleAmount": 150000,
      "feeAmount": 30000.00,
      "settlementAmount": 120000.00,
      "saleCount": 4,
      "cancelCount": 2
    },
    {
      "creatorId": 2,
      "creatorExternalId": "creator-2",
      "creatorName": "이강사",
      "totalSaleAmount": 60000,
      "totalRefundAmount": 0,
      "netSaleAmount": 60000,
      "feeAmount": 12000.00,
      "settlementAmount": 48000.00,
      "saleCount": 1,
      "cancelCount": 0
    }
  ],
  "grandTotal": 168000.00
}
```

---

### 에러 응답 형식

```json
{
  "timestamp": "2025-03-01T10:00:00",
  "code": "ALREADY_CANCELLED",
  "message": "이미 취소된 판매 내역입니다."
}
```

| 코드 | HTTP | 설명 |
|------|------|------|
| `CREATOR_NOT_FOUND` | 404 | 크리에이터를 찾을 수 없음 |
| `COURSE_NOT_FOUND` | 404 | 강의를 찾을 수 없음 |
| `SALE_NOT_FOUND` | 404 | 판매 내역을 찾을 수 없음 |
| `ALREADY_CANCELLED` | 400 | 이미 취소된 판매 내역 |
| `INVALID_REFUND_AMOUNT` | 400 | 환불 금액 > 결제 금액 |
| `INVALID_DATE_RANGE` | 400 | 종료일 < 시작일 |
| `INVALID_STATUS_TRANSITION` | 400 | 잘못된 상태 전환 |
| `SETTLEMENT_ALREADY_EXISTS` | 409 | 동일 기간 정산 중복 |

---

## 데이터 모델 설명

### 📊 ERD
![프로젝트 ERD](images/settlement.png)

### Creator (크리에이터)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | bigint PK | 내부 식별자 |
| external_id | varchar UK | 외부 식별자 (`"creator-1"`) |
| name | varchar | 이름 |

### Course (강의)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | bigint PK | 내부 식별자 |
| external_id | varchar UK | 외부 식별자 (`"course-1"`) |
| creator_id | bigint FK | 크리에이터 참조 |
| title | varchar | 강의명 |

### SaleRecord (판매 내역)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | bigint PK | 내부 식별자 |
| course_id | bigint FK | 강의 참조 |
| student_id | bigint | 수강생 ID |
| payment_amount | decimal(15,2) | 결제 금액 |
| paid_at | datetime | 결제 완료 일시 (KST) |

### CancelRecord (취소 내역)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | bigint PK | 내부 식별자 |
| sale_record_id | bigint FK(UK) | 원본 판매 내역 (1:1) |
| refund_amount | decimal(15,2) | 환불 금액 |
| cancelled_at | datetime | 취소 일시 (KST) |

### FeePolicy (수수료율 이력)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | bigint PK | 내부 식별자 |
| fee_rate | decimal(5,4) | 수수료율 (`0.2000` = 20%) |
| effective_from | datetime | 적용 시작 일시 |
| effective_to | datetime | 적용 종료 일시 (`null` = 현재 적용 중) |

수수료율을 변경하려면 현재 레코드의 `effective_to`를 설정하고 새 레코드를 추가합니다.

### Settlement (정산 확정 내역)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | bigint PK | 내부 식별자 |
| creator_id | bigint FK | 크리에이터 참조 |
| settlement_year | int | 정산 연도 |
| settlement_month | int | 정산 월 |
| total_sale_amount | decimal(15,2) | 총 판매 금액 |
| total_refund_amount | decimal(15,2) | 총 환불 금액 |
| net_sale_amount | decimal(15,2) | 순 판매 금액 |
| fee_amount | decimal(15,2) | 플랫폼 수수료 |
| settlement_amount | decimal(15,2) | 정산 예정 금액 |
| fee_rate | decimal(5,4) | 적용 수수료율 스냅샷 |
| status | varchar | `PENDING` / `CONFIRMED` / `PAID` |
| unique_key | varchar UK | 중복 방지 키 (`"1_2025_3"`) |
| created_at | datetime | 생성 일시 |
| updated_at | datetime | 수정 일시 |

---

## 테스트 실행 방법

```bash
./gradlew test
```

### 포함된 테스트 케이스

`src/test/java/com/example/settlement/SettlementServiceTest.java`

| 테스트 | 검증 내용 |
|--------|-----------|
| `creator1_march_settlement` | 판매 4건, 취소 2건 → 정산 120,000원 |
| `creator2_january_settlement` | 취소는 2월 발생 → 1월 환불 미포함, 정산 48,000원 |
| `creator2_february_settlement` | 판매 0, 환불 60,000 → 순매출 -60,000원 음수 케이스 |
| `creator2_march_settlement` | 3월 정상 판매, 취소 없음 → 정산 48,000원 |
| `creator3_march_empty_settlement` | 3월 판매 없음 → 모든 값 0 |
| `admin_march_settlement` | 운영자 집계 응답 구조 및 grandTotal 양수 확인 |

### 수동 테스트 (curl 예시)

```bash
# 판매 등록
curl -X POST http://localhost:8080/api/sales \
  -H "Content-Type: application/json" \
  -d '{"courseId":"course-1","studentId":"student-10","amount":50000,"paidAt":"2025-04-01T10:00:00"}'

# creator-1 2025년 3월 정산 조회
curl http://localhost:8080/api/settlements/creator/creator-1?yearMonth=2025-03

# 운영자 집계
curl "http://localhost:8080/api/settlements/admin?startDate=2025-03-01&endDate=2025-03-31"

# 엑셀 다운로드
curl -O -J "http://localhost:8080/api/settlements/admin/export?startDate=2025-03-01&endDate=2025-03-31"
```