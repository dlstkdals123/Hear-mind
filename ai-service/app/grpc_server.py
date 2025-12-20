"""
gRPC 서버 구현
Python AI 서비스 - 오디오 분석 처리
"""

import uuid
from concurrent import futures
from typing import List

import grpc

# gRPC 생성된 코드 import (proto 컴파일 후 사용)
# 실행 전에 protoc로 컴파일 필요
try:
    from . import analysis_pb2
    from . import analysis_pb2_grpc
except ImportError:
    # 개발 중 mock
    analysis_pb2 = None
    analysis_pb2_grpc = None

from app.preprocessing.audio_processor import AudioPreprocessor, AudioBlock
from app.analysis.emotion_analyzer import EmotionAnalyzer
from app.llm.summarizer import LLMSummarizer


class AnalysisServicer:
    """gRPC 분석 서비스 구현"""
    
    def __init__(self):
        self.preprocessor = AudioPreprocessor(block_duration_seconds=5)
        self.analyzer = EmotionAnalyzer(confidence_threshold=0.6)
        self.summarizer = LLMSummarizer()
    
    def AnalyzeAudio(self, request, context):
        """오디오 분석 수행"""
        try:
            task_id = request.task_id
            audio_data = request.audio_data
            file_format = request.file_format or "wav"
            
            print(f"[AI Service] Analyzing audio for task: {task_id}")
            
            # 설정 가져오기
            config = request.config
            block_duration = config.block_duration_seconds if config.block_duration_seconds > 0 else 5
            confidence_threshold = config.confidence_threshold if config.confidence_threshold > 0 else 0.6
            
            # 전처리기 설정 업데이트
            self.preprocessor = AudioPreprocessor(block_duration_seconds=block_duration)
            self.analyzer = EmotionAnalyzer(confidence_threshold=confidence_threshold)
            
            # 1. 오디오 로드
            audio = self.preprocessor.load_from_bytes(audio_data, file_format)
            total_duration = self.preprocessor.get_duration_formatted(audio)
            print(f"[AI Service] Audio loaded, duration: {total_duration}")
            
            # 2. 블록 분할
            blocks = self.preprocessor.segment(audio)
            print(f"[AI Service] Segmented into {len(blocks)} blocks")
            
            # 3. 각 블록 분석
            timeline = []
            all_emotions = []
            all_transcripts = []
            
            for i, block in enumerate(blocks):
                # 분석
                result, transcript = self.analyzer.analyze(block.audio)
                
                # Uncertainty 처리: 신뢰도가 낮으면 재분석
                if self.analyzer.should_merge(result.confidence):
                    # 전후 블록과 병합하여 재분석
                    merge_start = max(0, i - 1)
                    merge_end = min(len(blocks), i + 2)
                    merge_blocks = [b.audio for b in blocks[merge_start:merge_end]]
                    result, transcript = self.analyzer.analyze_merged(merge_blocks)
                    print(f"[AI Service] Block {block.block_id} re-analyzed (merged)")
                
                all_emotions.append(result.emotion)
                all_transcripts.append(transcript)
                
                # 타임라인 블록 생성
                timeline_block = analysis_pb2.TimelineBlock(
                    block_id=block.block_id,
                    start_time=block.start_time,
                    end_time=block.end_time,
                    transcript=transcript,
                    emotion=result.emotion,
                    confidence=result.confidence,
                    modality_scores=analysis_pb2.ModalityScores(
                        audio=result.audio_score,
                        text=result.text_score,
                    )
                )
                timeline.append(timeline_block)
            
            # 4. 전체 감정 결정
            overall_emotion = self.summarizer.determine_overall_emotion(all_emotions)
            
            # 5. LLM 요약
            summary_result = self.summarizer.summarize(
                all_transcripts, all_emotions, overall_emotion
            )
            
            # 코칭 팁 변환
            coaching_tips = [
                analysis_pb2.CoachingTip(
                    category=tip["category"],
                    tip=tip["tip"]
                )
                for tip in summary_result.coaching_tips
            ]
            
            print(f"[AI Service] Analysis completed for task: {task_id}")
            
            # 응답 생성
            return analysis_pb2.AnalysisResponse(
                session_id=str(uuid.uuid4()),
                overall_sentiment=overall_emotion,
                summary=summary_result.summary,
                emotion_causes=summary_result.emotion_causes,
                coaching_tips=coaching_tips,
                timeline=timeline,
                total_duration=total_duration,
                success=True,
                error_message="",
            )
            
        except Exception as e:
            print(f"[AI Service] Error: {str(e)}")
            return analysis_pb2.AnalysisResponse(
                success=False,
                error_message=str(e),
            )
    
    def AnalyzeAudioStream(self, request_iterator, context):
        """스트리밍 분석 (대용량 파일용) - 추후 구현"""
        # 청크 수집 및 병합 후 분석
        context.set_code(grpc.StatusCode.UNIMPLEMENTED)
        context.set_details("Streaming analysis not yet implemented")
        return analysis_pb2.AnalysisResponse(
            success=False,
            error_message="Streaming analysis not yet implemented"
        )


def serve(port: int = 50051):
    """gRPC 서버 시작"""
    server = grpc.server(futures.ThreadPoolExecutor(max_workers=10))
    
    if analysis_pb2_grpc:
        analysis_pb2_grpc.add_AnalysisServiceServicer_to_server(
            AnalysisServicer(), server
        )
    
    server.add_insecure_port(f'[::]:{port}')
    server.start()
    print(f"✅ AI Service gRPC server started on port {port}")
    server.wait_for_termination()


if __name__ == "__main__":
    serve()
