def format_time_range(start_sec: float, end_sec: float) -> str:
    m_start, s_start = divmod(int(start_sec), 60)
    m_end, s_end = divmod(int(end_sec), 60)
    return f"{m_start:02d}:{s_start:02d} ~ {m_end:02d}:{s_end:02d}"
