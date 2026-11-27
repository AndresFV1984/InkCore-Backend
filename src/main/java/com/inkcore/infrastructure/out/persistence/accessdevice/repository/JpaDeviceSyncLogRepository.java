package com.inkcore.infrastructure.out.persistence.accessdevice.repository;

import com.inkcore.infrastructure.out.persistence.accessdevice.entity.DeviceSyncLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface JpaDeviceSyncLogRepository extends JpaRepository<DeviceSyncLogEntity, String> {

    Page<DeviceSyncLogEntity> findAllByDeviceIdAndCompanyIdOrderByCreatedAtDesc(
            String deviceId,
            String companyId,
            Pageable pageable
    );

    long countByDeviceId(String deviceId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from DeviceSyncLogEntity l where l.deviceId = :deviceId and l.createdAt < :cutoff")
    int deleteByDeviceIdAndCreatedAtBefore(
            @Param("deviceId") String deviceId,
            @Param("cutoff") Instant cutoff
    );

    /**
     * Elimina filas antiguas de un device dejando solo las {@code keep} más recientes.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            DELETE FROM indicolors.device_sync_logs d
            WHERE d.device_id = :deviceId
              AND d.log_id NOT IN (
                SELECT x.log_id FROM (
                  SELECT log_id
                  FROM indicolors.device_sync_logs
                  WHERE device_id = :deviceId
                  ORDER BY created_at DESC, log_id DESC
                  LIMIT :keep
                ) x
              )
            """, nativeQuery = true)
    int deleteExcessForDevice(@Param("deviceId") String deviceId, @Param("keep") int keep);
}