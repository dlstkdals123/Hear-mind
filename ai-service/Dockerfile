FROM python:3.11-slim

WORKDIR /app

# Install ffmpeg for pydub
RUN apt-get update && apt-get install -y ffmpeg && rm -rf /var/lib/apt/lists/*

# Install Python dependencies
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Copy application code
COPY . .

# Generate gRPC code at build time
RUN python -c "from grpc_tools import protoc; protoc.main(['grpc_tools.protoc', '-Iprotos', '--python_out=app', '--grpc_python_out=app', 'protos/analysis.proto'])" || echo "Proto generation skipped"

EXPOSE 50051

CMD ["python", "-m", "app.main"]
