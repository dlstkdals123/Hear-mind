# HearMind 프론트엔드 화면별 API 매핑

> Base URL: `http://localhost:8080`  
> 모든 API는 `Authorization: Bearer {access_token}` 필요 (login/register/check-email 제외)

이 문서는 `images/` 폴더의 UI 스크린샷 5장과 실제 프론트엔드 코드(`frontend/src`)를 대조해 작성했습니다.

---

## 화면 ↔ 라우트 ↔ 페이지

| 이미지 | 화면 | React 페이지 | URL 예시 |
|--------|------|-------------|----------|
| frontend-01.png | 상담 상세 — 감정 차트 + 종합 분석 | `AnalysisPage.tsx` | `/{folderId}/{speechId}` |
| frontend-02.png | 상담 상세 — 감정 피크 + 상담 제안 | `AnalysisPage.tsx` (同 페이지 하단) | `/{folderId}/{speechId}` |
| frontend-03.png | 내담자 리포트 — 요약 + 주제 차트 + 추이(상단) | `ClientReportPage.tsx` | `/client/{clientId}` |
| frontend-04.png | 내담자 리포트 — 추이 차트 + 긍정/주의 + 패턴(1건) | `ClientReportPage.tsx` (同 페이지 중단) | `/client/{clientId}` |
| frontend-05.png | 내담자 리포트 — 주제별 감정 패턴 목록 | `ClientReportPage.tsx` (同 페이지 하단) | `/client/{clientId}` |

---

## frontend-01.png — 상담 상세 (감정 변화 분석 + 종합 분석)

![frontend-01](frontend-01.png)

### 화면 구성
- **좌측**: 상담 대화 스크립트 (파트별 segments, 피크 구간 하이라이트)
- **우측 상단**: 감정 변화 라인 차트 (중립/행복/분노/슬픔 탭)
- **우측 하단**: 상세 분석 → **종합 분석** 카드

### 사용 API (1개)

#### `GET /voice/{speechId}`

| 항목 | 내용 |
|------|------|
| Method | `GET` |
| Path | `/voice/{speechId}` |
| 프론트 함수 | `fetchSpeechDetail()` — `frontend/src/service/speechApi.ts` |
| 호출 위치 | `AnalysisPage.tsx` — `useQuery(["speech", speechId])` |

### 응답 JSON → UI 매핑

| UI 요소 | JSON 필드 | 설명 |
|---------|-----------|------|
| 헤더 — 상담 제목 | `voice_name` | 예: "학업 스트레스" |
| 헤더 — 회차 라벨 | `category_name` | 예: "김민수 · 12회차 상담" |
| 헤더 — 일시 | `voice_created_at` | ISO 8601 → `M.D (ddd) h:mm A` 포맷 |
| 헤더 — 길이 | `voice_duration` | 초 → "N분 N초" |
| **감정 변화 차트** Y축 데이터 | `emotionTimeline.neutral` | 선택 탭에 따라 `happiness`, `anger`, `sadness` |
| 차트 X축 (0:00 ~) | `voice_duration` + 보간 | 프론트에서 1초 단위 배열을 3배 보간해 부드러운 곡선 표시 |
| 감정 탭 (중립/행복/분노/슬픔) | — | UI 상태 (`selectedEmotion`), API 호출 추가 없음 |
| **종합 분석** 제목 | `analysis.summary.title` | 예: "종합 분석" |
| **종합 분석** 본문 | `analysis.summary.content` | GPT가 생성한 상담 요약 텍스트 |
| 좌측 스크립트 — 파트명 | `scripts[].part` | 예: "상담 시작" |
| 좌측 스크립트 — 화자/텍스트 | `scripts[].segments[].speaker`, `.text` | 상담사/내담자 발화 |
| 좌측 스크립트 — 피크 표시 | `scripts[].segments[].isPeak` | `true`이면 "감정 피크 구간" 뱃지 |

### Swagger / Postman 테스트
```
GET http://localhost:8080/voice/1
Authorization: Bearer {access_token}
```

---

## frontend-02.png — 상담 상세 (감정 피크 구간 + 상담 제안)

![frontend-02](frontend-02.png)

### 화면 구성
- frontend-01과 **동일 페이지**(`AnalysisPage`)를 아래로 스크롤한 영역
- **감정 피크 구간**: 분노/슬픔 반응 카드 (시간대, 트리거, 설명)
- **상담 제안**: bullet 목록

### 사용 API (1개 — frontend-01과 동일)

#### `GET /voice/{speechId}`

추가 API 호출 없음. 같은 응답의 `analysis` 하위 필드를 사용합니다.

### 응답 JSON → UI 매핑

| UI 요소 | JSON 필드 | 설명 |
|---------|-----------|------|
| 섹션 제목 "감정 피크 구간" | `analysis.emotionPeaks.title` | |
| 피크 카드 — 감정명 | `analysis.emotionPeaks.peaks[].emotion` | "분노" → UI에 "분노 반응", "슬픔" → "슬픔 반응" |
| 피크 카드 — 시간 | `analysis.emotionPeaks.peaks[].timeRange` | 예: "00:35 ~ 00:45" |
| 피크 카드 — 설명 문장 | `peaks[].trigger` + `peaks[].description` | `"{trigger} 시점에서 {description}"` 형태로 조합 |
| 피크 카드 색상 | `peaks[].emotion` | "분노" → 빨간 테두리, 그 외 → 파란 테두리 |
| API에 있으나 UI 미표시 | `peaks[].emoji`, `peaks[].intensity`, `peaks[].voiceFeatures` | 백엔드는 반환하나 현재 프론트는 렌더링하지 않음 |
| 섹션 제목 "상담 제안" | `analysis.suggestions.title` | |
| 제안 bullet 목록 | `analysis.suggestions.items[]` | 문자열 배열 |

### 데이터 생성 경로 (참고)
- 음성 업로드 시 `POST /voice/analyze` → AI 서버(8000) 분석 → DB 저장
- 이후 `GET /voice/{speechId}` 조회 시 DB에서 조립해 반환

---

## frontend-03.png — 내담자 리포트 (요약 + 주제 차트 + 추이 상단)

![frontend-03](frontend-03.png)

### 화면 구성
- 헤더: 내담자 이름, 나이, 총 상담 횟수, **새 상담 시작** 버튼
- 탭: **종합 분석** / 상담 기록
- **내담자 요약** 4칸 (이름, 나이, 총 상담 횟수, 최근 상담일)
- **주요 상담 주제** 막대 차트 + 분석 문장
- **감정 변화 추이** 라인 차트 (4감정, 상단 부분)

### 사용 API (1개 — 화면 로드 시)

#### `GET /client/{clientId}/report`

| 항목 | 내용 |
|------|------|
| Method | `GET` |
| Path | `/client/{clientId}/report` |
| Path param | `clientId` = 내담자 ID (= Category ID) |
| 프론트 함수 | `fetchClientReport()` — `speechApi.ts` |
| 호출 위치 | `ClientReportPage.tsx` — `useQuery(['clientReport', clientId])` |

> 백엔드 내부에서 완료된 상담 데이터를 모아 **AI 서버 `POST /api/ai/client/report`** (8000)를 호출해 `topicChart`, `emotionTrend`, `analysisText` 등을 생성합니다. 프론트는 8080 API만 호출합니다.

### 응답 JSON → UI 매핑 (frontend-03 구간)

| UI 요소 | JSON 필드 | 설명 |
|---------|-----------|------|
| 헤더 — "OO님의 감정 분석 리포트" | `summary.name` | |
| 헤더 부제 | `summary.name`, `summary.age`, `summary.gender`, `summary.totalSessions` | "김민수 · 19세 · 남성 · 총 12회 상담" |
| **내담자 요약 — 이름** | `summary.name` | |
| **내담자 요약 — 나이** | `summary.age` | |
| **내담자 요약 — 총 상담 횟수** | `summary.totalSessions` | |
| **내담자 요약 — 최근 상담일** | `summary.lastSession` | `yyyy.MM.dd` 또는 `-` |
| **주요 상담 주제** 막대 차트 X축 | `topicChart.labels[]` | 예: ["학업", "대인관계", "진로", "가족"] |
| 막대 차트 Y값 | `topicChart.data[]` | 주제별 상담 횟수 |
| 주제 아래 분석 문장 | `topicChart.labels[0]`, `topicChart.data[0]` | 1위 주제 기준으로 프론트가 문장 템플릿 생성 (고정 문구 + API 값) |
| **감정 변화 추이** X축 | `emotionTrend.labels[]` | 예: ["1회", "3회", "5회", ...] |
| 추이 차트 — 중립/분노/슬픔/행복 | `emotionTrend.neutral`, `.anger`, `.sadness`, `.happiness` | 회차별 평균 감정 점수 (0~100) |

### 부가 UI (같은 페이지, 별도 API)

| UI 동작 | API |
|---------|-----|
| **새 상담 시작** 버튼 | `/upload` 페이지로 이동 → 업로드 시 `POST /voice/analyze` |
| **수정** 버튼 (헤더) | `PUT /category/{id}` — `folderApi.updateFolder()` |

---

## frontend-04.png — 내담자 리포트 (추이 하단 + 긍정/주의 + 패턴 1건)

![frontend-04](frontend-04.png)

### 화면 구성
- **감정 변화 추이** 차트 하단 + AI 분석 텍스트
- **긍정적 변화** / **주의 필요 영역** 2열 카드
- **대화 주제별 감정 반응 패턴** 첫 번째 카드 (학업 관련)

### 사용 API (1개 — frontend-03과 동일)

#### `GET /client/{clientId}/report`

추가 호출 없음. 동일 `report` 객체의 하위 필드.

### 응답 JSON → UI 매핑 (frontend-04 구간)

| UI 요소 | JSON 필드 | 설명 |
|---------|-----------|------|
| 추이 차트 아래 분석 문단 | `analysisText` | AI Map-Reduce 종합 분석 (GPT 또는 fallback) |
| **긍정적 변화** bullet | `positiveChanges[]` | 문자열 배열 |
| **주의 필요 영역** bullet | `attentionAreas[]` | 문자열 배열 |
| 패턴 카드 — 좌측 색상 바 | `topicPatterns[].color` | hex (예: `#ef4444`) |
| 패턴 카드 — 제목 | `topicPatterns[].title` | 예: "학업 관련 대화" |
| 패턴 카드 — 주요 감정 | `topicPatterns[].emotions` | 예: "긴장, 불안, 분노" |
| 패턴 카드 — 설명 | `topicPatterns[].description` | 키워드·음성 특징 등 상세 설명 |

---

## frontend-05.png — 내담자 리포트 (주제별 감정 패턴 전체)

![frontend-05](frontend-05.png)

### 화면 구성
- **대화 주제별 감정 반응 패턴** 섹션 전체
- 학업 / 대인관계 / 진로 등 주제별 카드 목록

### 사용 API (1개 — frontend-03·04와 동일)

#### `GET /client/{clientId}/report`

### 응답 JSON → UI 매핑

| UI 요소 | JSON 필드 |
|---------|-----------|
| 섹션 제목 | (고정 UI 텍스트) |
| 패턴 카드 목록 | `topicPatterns[]` 배열 전체를 `map()` 렌더링 |
| 각 카드 | `color`, `title`, `emotions`, `description` |

### frontend-04 vs frontend-05
- **동일 API, 동일 필드** (`topicPatterns`)
- frontend-04는 스크롤 위치상 **첫 번째 패턴 카드**만 보이고, frontend-05는 **나머지 패턴 카드들**이 이어짐

---

## ClientReportPage — 상담 기록 탭 (스크린샷 없음, 참고)

frontend-03 헤더의 **「상담 기록」** 탭 클릭 시:

| UI | JSON 필드 |
|----|-----------|
| 상담 목록 | `sessions[]` |
| 각 항목 — 제목 | `sessions[].name` |
| 날짜 | `sessions[].created_at` |
| 길이 | `sessions[].duration_sec` |
| 감정 라벨 | `sessions[].category_name` |
| 클릭 시 이동 | `/{clientId}/{session.id}` → **frontend-01/02 화면** (`GET /voice/{speechId}`) |

---

## API 요약표

| API | frontend-01 | frontend-02 | frontend-03 | frontend-04 | frontend-05 |
|-----|:-----------:|:-----------:|:-----------:|:-----------:|:-----------:|
| `GET /voice/{speechId}` | ✅ | ✅ | — | — | — |
| `GET /client/{clientId}/report` | — | — | ✅ | ✅ | ✅ |
| `PUT /category/{id}` | — | — | ⚙️ 수정 모달 | ⚙️ | ⚙️ |

✅ = 화면 데이터 직접 사용 · ⚙️ = 같은 페이지 부가 기능

---

## 이 화면들로 가기 전에 필요한 API (진입 경로)

| 단계 | API | 용도 |
|------|-----|------|
| 1 | `POST /login` | 로그인, 토큰 발급 |
| 2 | `GET /category` | 홈 — 내담자 목록 |
| 3 | `GET /voice/list?category_id={id}` | 내담자별 상담 목록 |
| 3' | `GET /client/{clientId}/report` | 내담자 리포트 페이지 직접 진입 |
| 4 | `POST /voice/analyze` | 새 상담 업로드·분석 (리포트/상세 데이터 생성) |
| 5 | `GET /voice/{speechId}` | 상담 상세(frontend-01/02) 진입 |

---

## Swagger / Postman 빠른 테스트

```http
# 1. 로그인
POST http://localhost:8080/login
Content-Type: application/x-www-form-urlencoded

email=test@hearmind.com&password=password123

# 2. 상담 상세 (frontend-01, 02)
GET http://localhost:8080/voice/1
Authorization: Bearer {access_token}

# 3. 내담자 리포트 (frontend-03, 04, 05)
GET http://localhost:8080/client/1/report
Authorization: Bearer {access_token}
```

---

## 관련 소스 파일

| 구분 | 경로 |
|------|------|
| 상담 상세 페이지 | `frontend/src/pages/counseling/AnalysisPage.tsx` |
| 내담자 리포트 페이지 | `frontend/src/pages/client/ClientReportPage.tsx` |
| API 클라이언트 | `frontend/src/service/speechApi.ts` |
| 내담자 CRUD | `frontend/src/service/folderApi.ts` |
| 라우터 | `frontend/src/router.tsx` |
| 백엔드 Voice API | `backend/.../controller/VoiceController.java` |
| 백엔드 Client Report API | `backend/.../controller/ClientReportController.java` |
| API 명세 | `api_spec_voice.md`, `api_spec_client_report.md` |
