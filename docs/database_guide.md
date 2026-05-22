# HearMind - 데이터베이스 가이드

> SQLite 구성, 스키마, 파일 저장소

## 목차

1. [개요](#개요)
2. [설정](#설정)
3. [스키마](#스키마)
4. [파일 저장소](#파일-저장소)
5. [쿼리 예시](#쿼리-예시)
6. [레거시](#레거시)

---

## 개요

| 항목 | 값 |
|------|-----|
| DB | SQLite |
| 파일 | `backend/data/hearmind.db` |
| ORM | Spring Data JPA |
| DDL | `ddl-auto: update` (개발) |

백엔드는 **`backend/` 디렉터리에서 실행`**해야 `data/`, `uploads/` 경로가 올바르게 생성됩니다.

---

## 설정

**파일:** `backend/src/main/resources/application.yml`

```yaml
spring:
  datasource:
    url: jdbc:sqlite:${user.dir}/data/hearmind.db
    driver-class-name: org.sqlite.JDBC
  jpa:
    hibernate:
      ddl-auto: update
    database-platform: org.hibernate.community.dialect.SQLiteDialect

hearmind:
  upload-dir: ${user.dir}/uploads
  ai-server-url: http://localhost:8000
  cors-origins: http://localhost:5173
```

| 설정 | 설명 |
|------|------|
| `${user.dir}` | JVM 작업 디렉터리 (`backend/`에서 실행 시 `backend/`) |
| `ddl-auto: update` | 엔티티 변경 시 스키마 자동 반영 |

---

## 스키마

### users

```sql
-- 상담사 계정
CREATE TABLE users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    email VARCHAR NOT NULL UNIQUE,
    password_hash VARCHAR NOT NULL,
    name VARCHAR NOT NULL,
    gender VARCHAR,
    access_token VARCHAR
);
```

최초 기동 시 `test@hearmind.com` / `password123` 계정이 `DataInitializer`로 생성됩니다.

### categories

```sql
-- 내담자 (프론트엔드 "폴더")
CREATE TABLE categories (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name VARCHAR NOT NULL,
    age INTEGER,
    gender VARCHAR,
    user_id BIGINT NOT NULL
);
```

### voices

```sql
CREATE TABLE voices (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name VARCHAR NOT NULL,
    category_id BIGINT NOT NULL,
    user_id BIGINT,
    duration_sec INTEGER,
    preview_text VARCHAR,
    session_number INTEGER,
    file_path VARCHAR,
    category_name_label VARCHAR,
    status VARCHAR NOT NULL,  -- PENDING, PROCESSING, COMPLETED, FAILED
    error_message VARCHAR,
    created_at TIMESTAMP NOT NULL
);
```

### 관련 테이블

- `voice_segments` — STT·감정 구간
- `voice_analyses` — AI 요약·제안
- `emotion_peaks` — 감정 피크 구간

### VoiceStatus 흐름

```
PENDING → PROCESSING → COMPLETED
                    ↘ FAILED
```

---

## 파일 저장소

### 저장 경로

```
backend/uploads/{timestamp}_{original_filename}
```

예: `1779423468868_test_audio.wav`

`VoiceService`가 업로드 시 파일을 저장하고 `voices.file_path`에 절대 경로를 기록합니다. AI 서버는 이 경로를 `POST /api/ai/voice/analyze`의 `file_path`로 받습니다.

### 디렉터리 구조

```
backend/
├── data/
│   └── hearmind.db
└── uploads/
    └── *.wav, *.mp3
```

---

## 쿼리 예시

```bash
cd backend
sqlite3 data/hearmind.db
```

```sql
-- 테이블 목록
.tables

-- 상담사 목록
SELECT id, email, name FROM users;

-- 내담자별 상담 수
SELECT c.name, COUNT(v.id) AS sessions
FROM categories c
LEFT JOIN voices v ON v.category_id = c.id
GROUP BY c.id;

-- 최근 상담
SELECT id, name, status, created_at
FROM voices
ORDER BY created_at DESC
LIMIT 10;
```

---

## 레거시

### analysis_tasks 테이블

gRPC 비동기 API(`/api/upload`)용. 컬럼: `taskId`, `status`, `progress`, `result_json` 등.

### H2 Database

이전 문서의 H2 설정은 **현재 사용하지 않습니다.** DB는 SQLite입니다.

### PostgreSQL

운영 환경에서 PostgreSQL로 전환 시:

1. `build.gradle`에 `org.postgresql:postgresql` 추가
2. `application-prod.yml`에 PostgreSQL datasource 설정
3. `SQLiteDialect` → `PostgreSQLDialect` 변경

---

## 다음 문서

- [데이터 형식](./data_format.md)
- [API 레퍼런스](./api_reference.md)
- [개발 가이드](./development_guide.md)
