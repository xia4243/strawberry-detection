package com.strawberry.detection.repository;

import com.strawberry.detection.entity.DetectionRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DetectionRecordRepository extends JpaRepository<DetectionRecord, Long> {
    Page<DetectionRecord> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<DetectionRecord> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}
