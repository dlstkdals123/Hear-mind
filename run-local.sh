#!/bin/bash
# HearMind - 로컬 개발 실행 (AI + Backend)
# Frontend는 별도 터미널에서: cd frontend && npm run dev

set -e

echo "Starting HearMind..."

# 1. AI Server
echo "Starting AI Server (port 8000)..."
cd ai
if [ ! -d ".venv" ]; then
  python -m venv .venv
fi
source .venv/bin/activate
pip install -r requirements.txt -q
python main.py &
AI_PID=$!
cd ..

sleep 3

# 2. Backend
echo "Starting Backend (port 8080)..."
cd backend
./gradlew bootRun &
JAVA_PID=$!
cd ..

echo ""
echo "Servers started."
echo "  AI:       http://localhost:8000/docs"
echo "  Backend:  http://localhost:8080/swagger-ui.html"
echo "  Frontend: cd frontend && npm run dev  -> http://localhost:5173"
echo ""
echo "Press Ctrl+C to stop."

trap "kill $AI_PID $JAVA_PID 2>/dev/null; echo 'Stopped.'" EXIT
wait
