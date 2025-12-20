"""
Hear Mind AI Service - 메인 진입점
"""

import os
import subprocess
import sys
from pathlib import Path


def generate_grpc_code():
    """proto 파일에서 gRPC 코드 생성"""
    proto_dir = Path(__file__).parent.parent / "protos"
    output_dir = Path(__file__).parent
    proto_file = proto_dir / "analysis.proto"
    
    if not proto_file.exists():
        print(f"Proto file not found: {proto_file}")
        return False
    
    # grpc_tools를 사용하여 코드 생성
    try:
        from grpc_tools import protoc
        
        result = protoc.main([
            'grpc_tools.protoc',
            f'-I{proto_dir}',
            f'--python_out={output_dir}',
            f'--grpc_python_out={output_dir}',
            str(proto_file),
        ])
        
        if result == 0:
            print("✅ gRPC 코드 생성 완료")
            
            # import 문 수정 (상대 import로 변경)
            grpc_file = output_dir / "analysis_pb2_grpc.py"
            if grpc_file.exists():
                content = grpc_file.read_text()
                content = content.replace(
                    "import analysis_pb2",
                    "from . import analysis_pb2"
                )
                grpc_file.write_text(content)
            
            return True
        else:
            print(f"❌ gRPC 코드 생성 실패: {result}")
            return False
            
    except ImportError:
        print("grpc_tools not installed. Run: pip install grpcio-tools")
        return False


def main():
    """메인 함수"""
    print("🚀 Hear Mind AI Service 시작...")
    
    # gRPC 코드 생성
    if not generate_grpc_code():
        print("⚠️  gRPC 코드 없이 Mock 모드로 실행")
    
    # gRPC 서버 시작
    from app.grpc_server import serve
    
    port = int(os.environ.get("GRPC_PORT", "50051"))
    serve(port)


if __name__ == "__main__":
    main()
