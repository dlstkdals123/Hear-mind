"""
오디오 전처리 모듈
오디오 로딩, 세그먼트 분할
"""

import io
from dataclasses import dataclass
from typing import List, Optional

from pydub import AudioSegment


@dataclass
class AudioBlock:
    """오디오 블록"""
    block_id: int
    audio: AudioSegment
    start_ms: int
    end_ms: int
    
    @property
    def start_time(self) -> str:
        """시작 시간 (HH:MM:SS)"""
        return self._ms_to_time(self.start_ms)
    
    @property
    def end_time(self) -> str:
        """종료 시간 (HH:MM:SS)"""
        return self._ms_to_time(self.end_ms)
    
    @staticmethod
    def _ms_to_time(ms: int) -> str:
        """밀리초를 HH:MM:SS 형식으로 변환"""
        total_seconds = ms // 1000
        hours = total_seconds // 3600
        minutes = (total_seconds % 3600) // 60
        seconds = total_seconds % 60
        return f"{hours:02d}:{minutes:02d}:{seconds:02d}"


class AudioPreprocessor:
    """오디오 전처리기"""
    
    TARGET_SAMPLE_RATE = 16000
    
    def __init__(self, block_duration_seconds: int = 5):
        self.block_duration_ms = block_duration_seconds * 1000
    
    def load_from_bytes(self, audio_data: bytes, file_format: str) -> AudioSegment:
        """바이트 데이터에서 오디오 로드"""
        audio_io = io.BytesIO(audio_data)
        
        if file_format.lower() in ["wav", "wave"]:
            audio = AudioSegment.from_wav(audio_io)
        elif file_format.lower() == "mp3":
            audio = AudioSegment.from_mp3(audio_io)
        else:
            audio = AudioSegment.from_file(audio_io, format=file_format)
        
        # 모노로 변환
        if audio.channels > 1:
            audio = audio.set_channels(1)
        
        # 샘플레이트 정규화
        if audio.frame_rate != self.TARGET_SAMPLE_RATE:
            audio = audio.set_frame_rate(self.TARGET_SAMPLE_RATE)
        
        return audio
    
    def segment(self, audio: AudioSegment) -> List[AudioBlock]:
        """오디오를 블록으로 분할"""
        blocks = []
        total_duration = len(audio)
        
        block_id = 1
        start_ms = 0
        
        while start_ms < total_duration:
            end_ms = min(start_ms + self.block_duration_ms, total_duration)
            block_audio = audio[start_ms:end_ms]
            
            blocks.append(AudioBlock(
                block_id=block_id,
                audio=block_audio,
                start_ms=start_ms,
                end_ms=end_ms,
            ))
            
            block_id += 1
            start_ms = end_ms
        
        return blocks
    
    def get_duration_formatted(self, audio: AudioSegment) -> str:
        """오디오 길이를 HH:MM:SS 형식으로 반환"""
        total_ms = len(audio)
        total_seconds = total_ms // 1000
        hours = total_seconds // 3600
        minutes = (total_seconds % 3600) // 60
        seconds = total_seconds % 60
        return f"{hours:02d}:{minutes:02d}:{seconds:02d}"
