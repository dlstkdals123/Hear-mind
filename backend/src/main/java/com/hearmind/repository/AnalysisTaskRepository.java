package com.hearmind.repository;

import com.hearmind.entity.AnalysisTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AnalysisTaskRepository extends JpaRepository<AnalysisTask, String> {
}
