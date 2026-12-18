package com.crowdclock.api;

import com.crowdclock.api.ApiModels.DashboardDto;
import com.crowdclock.api.ApiModels.EventDto;
import com.crowdclock.api.ApiModels.EventRequest;
import com.crowdclock.api.ApiModels.ZoneDto;
import com.crowdclock.api.ApiModels.ZoneRequest;
import com.crowdclock.service.CrowdClockService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class EventApiController {
    private final CrowdClockService crowdClockService;

    public EventApiController(CrowdClockService crowdClockService) {
        this.crowdClockService = crowdClockService;
    }

    @GetMapping
    public List<EventDto> listEvents() {
        return crowdClockService.listEvents();
    }

    @PostMapping
    public ResponseEntity<EventDto> createEvent(@Valid @RequestBody EventRequest request) {
        return ResponseEntity.status(201).body(crowdClockService.createEvent(request));
    }

    @PutMapping("/{eventId}")
    public EventDto updateEvent(@PathVariable long eventId, @Valid @RequestBody EventRequest request) {
        return crowdClockService.updateEvent(eventId, request);
    }

    @DeleteMapping("/{eventId}")
    public ResponseEntity<Void> deleteEvent(@PathVariable long eventId) {
        crowdClockService.deleteEvent(eventId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{eventId}/dashboard")
    public DashboardDto dashboard(@PathVariable long eventId) {
        return crowdClockService.dashboard(eventId);
    }

    @PostMapping("/{eventId}/zones")
    public ResponseEntity<ZoneDto> createZone(@PathVariable long eventId, @Valid @RequestBody ZoneRequest request) {
        return ResponseEntity.status(201).body(crowdClockService.createZone(eventId, request));
    }

    @GetMapping(value = "/{eventId}/export.csv", produces = "text/csv")
    public ResponseEntity<byte[]> exportCsv(@PathVariable long eventId) {
        byte[] csv = crowdClockService.exportCsv(eventId).getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename("crowdclock-event-" + eventId + ".csv").build());
        return ResponseEntity.ok().headers(headers).body(csv);
    }
}
