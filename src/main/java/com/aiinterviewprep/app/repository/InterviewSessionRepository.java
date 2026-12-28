package com.aiinterviewprep.app.repository;

import com.aiinterviewprep.app.entity.InterviewSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InterviewSessionRepository extends JpaRepository<InterviewSession, Long> {
    List<InterviewSession> findTop10ByOrderByCreatedAtDesc();
    List<InterviewSession> findAllByOrderByCreatedAtAsc();
}