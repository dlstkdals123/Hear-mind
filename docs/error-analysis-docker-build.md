# Docker Build Error Analysis Report

> **참고:** 루트 `docker-compose.yml`은 레거시 gRPC `ai-service`용입니다. 현재 웹 앱 개발은 [development_guide.md](./development_guide.md)의 개별 실행(AI `ai/` + Backend + Frontend)을 사용하세요.

**Date:** 2025-12-20 12:40 KST

---

## 에러 요약

```
failed to solve: eclipse-temurin:17-jre-alpine: 
failed to resolve source metadata for docker.io/library/eclipse-temurin:17-jre-alpine: 
no match for platform in manifest: not found
```

---

## 원인 분석

### 1. 플랫폼 호환성 문제
- **문제:** `eclipse-temurin:17-jre-alpine` 이미지가 **ARM64 (Apple Silicon)** 플랫폼을 지원하지 않음
- **환경:** macOS with Apple Silicon (M1/M2/M3 chip)
- **Docker Desktop:** ARM64 네이티브로 실행 중

### 2. Alpine 이미지 제한
- Alpine 기반 JRE 이미지(`-alpine` suffix)는 일부 플랫폼에서 지원되지 않음
- 특히 ARM64 아키텍처에서 Alpine 변형이 없는 경우가 있음

---

## 해결 방안

### 옵션 1: 일반 이미지 사용 (권장) ✓
`eclipse-temurin:17-jre` (Alpine 없는 버전) 사용
- ARM64 지원됨
- 이미지 크기가 약간 크지만 호환성 보장

### 옵션 2: Amazon Corretto 사용
`amazoncorretto:17-alpine` - ARM64 지원 가능

### 옵션 3: 멀티 플랫폼 빌드
```bash
docker buildx build --platform linux/amd64 ...
```
- x86_64 에뮬레이션 사용 (성능 저하)

---

## 적용된 수정

**파일:** `backend/Dockerfile`

```diff
- FROM eclipse-temurin:17-jre-alpine
+ FROM eclipse-temurin:17-jre
```

---

## 추가 경고 (참고)

```
WARN: the attribute `version` is obsolete
```
- Docker Compose v2에서 `version` 속성이 더 이상 필요하지 않음
- 기능에 영향 없음 (경고만 표시)
- 필요시 `docker-compose.yml`에서 `version: '3.8'` 줄 제거

---

## 다음 단계

1. 수정된 Dockerfile로 다시 빌드:
   ```bash
   docker-compose build --no-cache backend
   docker-compose up
   ```

2. 또는 전체 재빌드:
   ```bash
   docker-compose up --build
   ```
