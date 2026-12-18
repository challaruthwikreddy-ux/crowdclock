package com.crowdclock.repository;

import com.crowdclock.domain.CrowdZone;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CrowdZoneRepository extends JpaRepository<CrowdZone, Long> {
    List<CrowdZone> findAllByEvent_IdOrderByNameAsc(Long eventId);
}
