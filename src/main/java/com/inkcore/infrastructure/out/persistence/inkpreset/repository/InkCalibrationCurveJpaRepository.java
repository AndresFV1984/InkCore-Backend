package com.inkcore.infrastructure.out.persistence.inkpreset.repository;

import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkCalibrationCurveEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InkCalibrationCurveJpaRepository extends JpaRepository<InkCalibrationCurveEntity, String> {

    List<InkCalibrationCurveEntity> findByInkPaperProfileIdOrderByChannelAscVersionDesc(String paperProfileId);

    Optional<InkCalibrationCurveEntity> findFirstByInkPaperProfileIdAndChannelOrderByVersionDesc(
            String paperProfileId, String channel
    );

    @Query("""
            select coalesce(max(c.version), 0) from InkCalibrationCurveEntity c
            where c.inkPaperProfileId = :paperProfileId and c.channel = :channel
            """)
    int maxVersion(@Param("paperProfileId") String paperProfileId, @Param("channel") String channel);
}
