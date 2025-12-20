#!/bin/bash

# Hear Mind - 로컬 개발 실행 스크립트

echo "🚀 Hear Mind 서버 시작..."

# 1. Python AI 서비스 시작
echo "📦 Python AI Service 시작..."
cd ai-service
pip install -r requirements.txt -q
python -m app.main &
AI_PID=$!
cd ..

echo "⏳ AI Service 준비 대기 (5초)..."
sleep 5

# 2. Java Backend 시작
echo "☕ Java Backend 시작..."
cd backend
./gradlew bootRun &
JAVA_PID=$!
cd ..

echo ""
echo "✅ 서버 시작 완료!"
echo ""
echo "📖 API 문서: http://localhost:8080/swagger-ui.html"
echo "💾 H2 Console: http://localhost:8080/h2-console"
echo ""
echo "종료하려면 Ctrl+C를 누르세요."

# 종료 핸들러
trap "kill $AI_PID $JAVA_PID 2>/dev/null; echo '👋 서버 종료됨'" EXIT

wait
