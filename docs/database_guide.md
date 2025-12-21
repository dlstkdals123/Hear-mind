# Hear Mind - 데이터베이스 가이드

> 데이터베이스 구성, 스키마, 쿼리, 마이그레이션 가이드

## 목차
1. [파일 저장소](#파일-저장소)
2. [데이터베이스 개요](#데이터베이스-개요)
3. [설정](#설정)
4. [스키마](#스키마)
5. [엔티티 상세](#엔티티-상세)
6. [Repository](#repository)
7. [쿼리 예시](#쿼리-예시)
8. [H2 Console 사용법](#h2-console-사용법)
9. [PostgreSQL 마이그레이션](#postgresql-마이그레이션)

---

## 파일 저장소

업로드된 오디오 파일의 저장 위치 및 관리 방법입니다.

### 저장 경로

```
./uploads/{taskId}.{확장자}
```

**예시:**
| 원본 파일 | 저장 경로 |
|-----------|-----------|
| `sample.wav` | `./uploads/550e8400-e29b-41d4-a716-446655440000.wav` |
| `counseling.mp3` | `./uploads/6ba7b810-9dad-11d1-80b4-00c04fd430c8.mp3` |

### 설정

**application.yml:**
```yaml
app:
  upload-dir: ./uploads
```

### 저장 로직

**AnalysisService.java:**
```java
String taskId = UUID.randomUUID().toString();
String originalFilename = file.getOriginalFilename();
String extension = getFileExtension(originalFilename);
String savedFilename = taskId + "." + extension;
Path savedPath = Paths.get(uploadDir, savedFilename);

Files.copy(file.getInputStream(), savedPath);
```

### DB에 저장되는 파일 정보

| 컬럼 | 저장 값 | 예시 |
|------|---------|------|
| `original_filename` | 원본 파일명 | `sample.wav` |
| `saved_filepath` | 저장 경로 | `./uploads/550e8400-....wav` |

### 폴더 구조

```
Hear Mind/
├── uploads/                    # 업로드된 오디오 파일
│   ├── 550e8400-e29b-41d4-a716-446655440000.wav
│   ├── 6ba7b810-9dad-11d1-80b4-00c04fd430c8.mp3
│   └── ...
├── data/                       # H2 데이터베이스 파일
│   ├── hearmind.mv.db
│   └── hearmind.trace.db
└── ...
```

### Docker 환경

Docker 환경에서는 `volumes`로 마운트되어 컨테이너 외부에 저장됩니다:

```yaml
# docker-compose.yml
services:
  backend:
    volumes:
      - ./uploads:/app/uploads
      - ./data:/app/data
```

> ⚠️ **주의**: 컨테이너 삭제 시에도 파일이 보존되려면 반드시 볼륨 마운트가 필요합니다.

---

## 데이터베이스 개요

### 사용 데이터베이스

| 환경 | 데이터베이스 | 설명 |
|------|-------------|------|
| 개발 (local) | H2 (File Mode) | 경량 임베디드 DB, 파일 기반 |
| Docker | H2 (File Mode) | 컨테이너 내 파일 저장 |
| 운영 (production) | PostgreSQL | 권장 운영 DB |

### 데이터 모델

```
┌─────────────────────────────────────────────────────────────┐
│                      analysis_tasks                          │
├─────────────────────────────────────────────────────────────┤
│  id (PK)           VARCHAR(36)    - UUID                    │
│  status            VARCHAR(20)    - ENUM                    │
│  progress          DOUBLE         - 0.0 ~ 1.0               │
│  message           TEXT           - 상태 메시지              │
│  original_filename VARCHAR(255)   - 원본 파일명              │
│  saved_filepath    VARCHAR(500)   - 저장 경로               │
│  client_name       VARCHAR(100)   - 내담자 이름              │
│  counselor_name    VARCHAR(100)   - 상담사 이름              │
│  session_date      VARCHAR(20)    - 상담 날짜               │
│  notes             TEXT           - 메모                    │
│  result_json       CLOB           - 분석 결과 JSON          │
│  created_at        TIMESTAMP      - 생성 시간               │
│  updated_at        TIMESTAMP      - 수정 시간               │
│  completed_at      TIMESTAMP      - 완료 시간               │
└─────────────────────────────────────────────────────────────┘
```

---

## 설정

### application.yml (개발용)

**파일:** `backend/src/main/resources/application.yml`

```yaml
spring:
  # H2 Database (개발용)
  datasource:
    url: jdbc:h2:file:./data/hearmind;DB_CLOSE_DELAY=-1
    driver-class-name: org.h2.Driver
    username: sa
    password: 

  h2:
    console:
      enabled: true
      path: /h2-console

  jpa:
    hibernate:
      ddl-auto: update    # 스키마 자동 업데이트
    show-sql: true        # SQL 로그 출력
    properties:
      hibernate:
        format_sql: true  # SQL 포맷팅
```

### 설정 옵션 설명

| 옵션 | 값 | 설명 |
|------|-----|------|
| `datasource.url` | `jdbc:h2:file:./data/hearmind` | 파일 기반 H2 DB |
| `jpa.hibernate.ddl-auto` | `update` | 엔티티 변경 시 스키마 자동 업데이트 |
| `h2.console.enabled` | `true` | H2 웹 콘솔 활성화 |

### DDL Auto 옵션

| 값 | 설명 | 용도 |
|----|------|------|
| `none` | 아무것도 하지 않음 | 운영 |
| `validate` | 스키마 검증만 | 운영 |
| `update` | 엔티티에 맞게 스키마 업데이트 | 개발 |
| `create` | 시작 시 테이블 생성 | 테스트 |
| `create-drop` | 시작 시 생성, 종료 시 삭제 | 테스트 |

---

## 스키마

### analysis_tasks 테이블

```sql
CREATE TABLE analysis_tasks (
    -- 기본 키 (UUID)
    id VARCHAR(36) PRIMARY KEY,
    
    -- 작업 상태
    status VARCHAR(20) NOT NULL,            -- PENDING, PROCESSING, COMPLETED, FAILED
    progress DOUBLE PRECISION NOT NULL,     -- 0.0 ~ 1.0
    message TEXT,                           -- 상태 메시지
    
    -- 파일 정보
    original_filename VARCHAR(255) NOT NULL,
    saved_filepath VARCHAR(500) NOT NULL,
    
    -- 상담 메타데이터
    client_name VARCHAR(100),               -- 내담자 이름
    counselor_name VARCHAR(100),            -- 상담사 이름
    session_date VARCHAR(20),               -- 상담 날짜
    notes TEXT,                             -- 메모
    
    -- 분석 결과
    result_json CLOB,                       -- JSON 형태 저장
    
    -- 시간 정보
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    completed_at TIMESTAMP
);
```

### 인덱스 (권장)

```sql
-- 상태별 조회 최적화
CREATE INDEX idx_analysis_tasks_status ON analysis_tasks(status);

-- 생성 시간 정렬 조회
CREATE INDEX idx_analysis_tasks_created_at ON analysis_tasks(created_at DESC);

-- 상담사별 조회
CREATE INDEX idx_analysis_tasks_counselor ON analysis_tasks(counselor_name);
```

---

## 엔티티 상세

### AnalysisTask 엔티티

**파일:** `backend/src/main/java/com/hearmind/entity/AnalysisTask.java`

```java
@Entity
@Table(name = "analysis_tasks")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisTask {

    @Id
    @Column(length = 36)
    private String id;  // UUID 문자열

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;

    @Column(nullable = false)
    private Double progress;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(nullable = false)
    private String originalFilename;

    @Column(nullable = false)
    private String savedFilepath;

    private String clientName;
    private String counselorName;
    private String sessionDate;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(columnDefinition = "CLOB")
    private String resultJson;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) status = TaskStatus.PENDING;
        if (progress == null) progress = 0.0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum TaskStatus {
        PENDING,      // 대기 중
        PROCESSING,   // 처리 중
        COMPLETED,    // 완료
        FAILED        // 실패
    }
}
```

### 필드 상세 설명

| 필드 | 타입 | 제약 | 설명 |
|------|------|------|------|
| `id` | String | PK, 36자 | UUID 형식 (예: `550e8400-e29b-41d4-a716-446655440000`) |
| `status` | Enum (String) | NOT NULL | 작업 상태 (4가지) |
| `progress` | Double | NOT NULL | 진행률 0.0 ~ 1.0 (100% = 1.0) |
| `message` | String (TEXT) | Nullable | 현재 상태 메시지 |
| `originalFilename` | String | NOT NULL | 업로드된 원본 파일명 |
| `savedFilepath` | String | NOT NULL | 서버에 저장된 파일 경로 |
| `clientName` | String | Nullable | 내담자 이름 (선택 입력) |
| `counselorName` | String | Nullable | 상담사 이름 (선택 입력) |
| `sessionDate` | String | Nullable | 상담 날짜 (선택 입력) |
| `notes` | String (TEXT) | Nullable | 추가 메모 |
| `resultJson` | String (CLOB) | Nullable | 분석 완료 시 JSON 결과 |
| `createdAt` | LocalDateTime | NOT NULL, Auto | 생성 시간 |
| `updatedAt` | LocalDateTime | Nullable, Auto | 마지막 수정 시간 |
| `completedAt` | LocalDateTime | Nullable | 분석 완료 시간 |

### TaskStatus 상태 흐름

```
┌─────────┐    분석 시작    ┌────────────┐    성공     ┌───────────┐
│ PENDING │ ─────────────▶ │ PROCESSING │ ─────────▶ │ COMPLETED │
└─────────┘                └────────────┘            └───────────┘
                                  │
                                  │ 실패
                                  ▼
                            ┌──────────┐
                            │  FAILED  │
                            └──────────┘
```

---

## Repository

### AnalysisTaskRepository

**파일:** `backend/src/main/java/com/hearmind/repository/AnalysisTaskRepository.java`

```java
@Repository
public interface AnalysisTaskRepository extends JpaRepository<AnalysisTask, String> {
    // 기본 CRUD 메서드 자동 제공
}
```

### 기본 제공 메서드 (JpaRepository)

| 메서드 | 설명 |
|--------|------|
| `save(entity)` | 저장 (Insert/Update) |
| `findById(id)` | ID로 조회 |
| `findAll()` | 전체 조회 |
| `existsById(id)` | 존재 여부 확인 |
| `deleteById(id)` | ID로 삭제 |
| `count()` | 전체 개수 |

### 커스텀 쿼리 추가 예시

```java
@Repository
public interface AnalysisTaskRepository extends JpaRepository<AnalysisTask, String> {
    
    // 상태별 조회
    List<AnalysisTask> findByStatus(TaskStatus status);
    
    // 상담사별 조회
    List<AnalysisTask> findByCounselorName(String counselorName);
    
    // 날짜 범위 조회
    List<AnalysisTask> findByCreatedAtBetween(
        LocalDateTime start, LocalDateTime end
    );
    
    // 최근 분석 조회 (상위 N개)
    List<AnalysisTask> findTop10ByOrderByCreatedAtDesc();
    
    // 완료된 분석 개수
    long countByStatus(TaskStatus status);
    
    // JPQL 커스텀 쿼리
    @Query("SELECT t FROM AnalysisTask t WHERE t.status = :status ORDER BY t.createdAt DESC")
    List<AnalysisTask> findRecentByStatus(@Param("status") TaskStatus status);
}
```

---

## 쿼리 예시

### 기본 CRUD

```sql
-- 전체 조회
SELECT * FROM analysis_tasks;

-- ID로 조회
SELECT * FROM analysis_tasks WHERE id = '550e8400-e29b-41d4-a716-446655440000';

-- 상태별 조회
SELECT * FROM analysis_tasks WHERE status = 'COMPLETED';

-- 진행 중인 작업
SELECT * FROM analysis_tasks WHERE status = 'PROCESSING';

-- 최근 10개 조회
SELECT * FROM analysis_tasks ORDER BY created_at DESC LIMIT 10;
```

### 통계 쿼리

```sql
-- 상태별 개수
SELECT status, COUNT(*) as count 
FROM analysis_tasks 
GROUP BY status;

-- 일별 분석 건수
SELECT DATE(created_at) as date, COUNT(*) as count
FROM analysis_tasks
WHERE status = 'COMPLETED'
GROUP BY DATE(created_at)
ORDER BY date DESC;

-- 상담사별 분석 건수
SELECT counselor_name, COUNT(*) as count
FROM analysis_tasks
WHERE counselor_name IS NOT NULL
GROUP BY counselor_name
ORDER BY count DESC;

-- 평균 처리 시간 (완료된 건)
SELECT AVG(TIMESTAMPDIFF(SECOND, created_at, completed_at)) as avg_seconds
FROM analysis_tasks
WHERE status = 'COMPLETED';
```

### result_json 내부 조회 (H2)

```sql
-- JSON 결과가 있는 완료 건 조회
SELECT id, 
       JSON_VALUE(result_json, '$.overallSentiment') as sentiment,
       JSON_VALUE(result_json, '$.totalDuration') as duration
FROM analysis_tasks
WHERE status = 'COMPLETED';
```

---

## H2 Console 사용법

### 접속 정보

| 항목 | 값 |
|------|-----|
| URL | `http://localhost:8080/h2-console` |
| JDBC URL | `jdbc:h2:file:./data/hearmind` |
| User Name | `sa` |
| Password | (비어있음) |

### 접속 화면

```
┌─────────────────────────────────────────────┐
│              H2 Console                     │
├─────────────────────────────────────────────┤
│  Setting: Generic H2 (Embedded)             │
│  Driver Class: org.h2.Driver                │
│  JDBC URL: jdbc:h2:file:./data/hearmind     │
│  User Name: sa                              │
│  Password: [                    ]           │
│                                             │
│  [Connect]                                  │
└─────────────────────────────────────────────┘
```

### 주요 기능

1. **SQL 실행**: 왼쪽 쿼리 창에 SQL 입력 후 Run 클릭
2. **테이블 구조 확인**: 왼쪽 트리에서 테이블 클릭
3. **데이터 편집**: 쿼리 결과에서 직접 수정 가능
4. **내보내기**: Script 메뉴로 SQL 덤프

### 유용한 H2 명령어

```sql
-- 테이블 목록
SHOW TABLES;

-- 테이블 구조
SHOW COLUMNS FROM analysis_tasks;

-- 인덱스 목록
SHOW INDEXES FROM analysis_tasks;

-- 데이터베이스 정보
SELECT * FROM INFORMATION_SCHEMA.TABLES;
```

---

## PostgreSQL 마이그레이션

### 의존성 추가

**build.gradle:**

```gradle
dependencies {
    // H2는 개발용으로 유지
    runtimeOnly 'com.h2database:h2'
    
    // PostgreSQL 추가
    runtimeOnly 'org.postgresql:postgresql'
}
```

### 운영 설정 추가

**application-prod.yml:**

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/hearmind
    driver-class-name: org.postgresql.Driver
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

  jpa:
    hibernate:
      ddl-auto: validate  # 운영에서는 validate 권장
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect

  # H2 콘솔 비활성화
  h2:
    console:
      enabled: false
```

### PostgreSQL 테이블 생성

```sql
-- PostgreSQL용 DDL
CREATE TABLE analysis_tasks (
    id VARCHAR(36) PRIMARY KEY,
    status VARCHAR(20) NOT NULL,
    progress DOUBLE PRECISION NOT NULL,
    message TEXT,
    original_filename VARCHAR(255) NOT NULL,
    saved_filepath VARCHAR(500) NOT NULL,
    client_name VARCHAR(100),
    counselor_name VARCHAR(100),
    session_date VARCHAR(20),
    notes TEXT,
    result_json TEXT,  -- PostgreSQL에서는 TEXT 또는 JSONB 사용
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    completed_at TIMESTAMP
);

-- 인덱스
CREATE INDEX idx_analysis_tasks_status ON analysis_tasks(status);
CREATE INDEX idx_analysis_tasks_created_at ON analysis_tasks(created_at DESC);
```

### JSONB 활용 (PostgreSQL 권장)

```sql
-- result_json을 JSONB로 변경 (더 효율적인 JSON 쿼리)
ALTER TABLE analysis_tasks 
ALTER COLUMN result_json TYPE JSONB USING result_json::JSONB;

-- JSONB 인덱스
CREATE INDEX idx_result_json_sentiment 
ON analysis_tasks ((result_json->>'overallSentiment'));

-- JSONB 쿼리 예시
SELECT id, result_json->>'overallSentiment' as sentiment
FROM analysis_tasks
WHERE result_json->>'overallSentiment' = 'Fear';
```

### Docker Compose with PostgreSQL

```yaml
services:
  db:
    image: postgres:15
    environment:
      POSTGRES_DB: hearmind
      POSTGRES_USER: hearmind
      POSTGRES_PASSWORD: secret
    volumes:
      - postgres_data:/var/lib/postgresql/data
    ports:
      - "5432:5432"

  backend:
    # ...
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - DB_USERNAME=hearmind
      - DB_PASSWORD=secret
    depends_on:
      - db

volumes:
  postgres_data:
```

---

## 데이터 백업 및 복원

### H2 백업

```bash
# 데이터 디렉토리 복사
cp -r data/hearmind.* backup/

# SQL 덤프 (H2 Console에서)
SCRIPT TO 'backup.sql';
```

### H2 복원

```bash
# 파일 복원
cp backup/hearmind.* data/

# SQL 복원 (H2 Console에서)
RUNSCRIPT FROM 'backup.sql';
```

### PostgreSQL 백업

```bash
# 덤프
pg_dump -U hearmind -d hearmind > backup.sql

# 복원
psql -U hearmind -d hearmind < backup.sql
```

---

## 다음 문서

- [시스템 아키텍처](./architecture.md)
- [API 레퍼런스](./api_reference.md)
- [데이터 형식](./data_format.md)
- [개발 가이드](./development_guide.md)
