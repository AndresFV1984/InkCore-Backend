package com.inkcore.infrastructure.out.persistence.inkpreset.repository;

import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPresetFeedbackEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InkPresetFeedbackJpaRepository extends JpaRepository<InkPresetFeedbackEntity, String> {
    List<InkPresetFeedbackEntity> findByInkPresetJobIdOrderByCreatedAtDesc(String jobId);

    void deleteByInkPresetJobId(String inkPresetJobId);
}
