package com.crowdclock.api;

import com.crowdclock.api.ApiModels.ZoneDto;
import com.crowdclock.api.ApiModels.ZoneUpdateRequest;
import com.crowdclock.service.CrowdClockService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/zones")
public class CrowdZoneApiController {
    private final CrowdClockService crowdClockService;

    public CrowdZoneApiController(CrowdClockService crowdClockService) {
        this.crowdClockService = crowdClockService;
    }

    @PutMapping("/{zoneId}")
    public ZoneDto updateZone(@PathVariable long zoneId, @Valid @RequestBody ZoneUpdateRequest request) {
        return crowdClockService.updateZone(zoneId, request);
    }

    @DeleteMapping("/{zoneId}")
    public ResponseEntity<Void> deleteZone(@PathVariable long zoneId) {
        crowdClockService.deleteZone(zoneId);
        return ResponseEntity.noContent().build();
    }
}
