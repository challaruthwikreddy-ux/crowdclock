package com.crowdclock.repository;

import com.crowdclock.domain.CrowdSnapshot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CrowdSnapshotRepository extends JpaRepository<CrowdSnapshot, Long> {
    List<CrowdSnapshot> findTop36ByEvent_IdOrderByCapturedAtDesc(Long eventId);
}
