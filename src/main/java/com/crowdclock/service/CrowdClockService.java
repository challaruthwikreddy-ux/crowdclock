package com.crowdclock.service;

import com.crowdclock.api.ApiModels.AlertDto;
import com.crowdclock.api.ApiModels.DashboardDto;
import com.crowdclock.api.ApiModels.EventDto;
import com.crowdclock.api.ApiModels.EventRequest;
import com.crowdclock.api.ApiModels.SnapshotDto;
import com.crowdclock.api.ApiModels.SummaryDto;
import com.crowdclock.api.ApiModels.ZoneDto;
import com.crowdclock.api.ApiModels.ZoneRequest;
import com.crowdclock.api.ApiModels.ZoneUpdateRequest;
import com.crowdclock.domain.CrowdSnapshot;
import com.crowdclock.domain.CrowdZone;
import com.crowdclock.domain.Event;
import com.crowdclock.repository.CrowdSnapshotRepository;
import com.crowdclock.repository.CrowdZoneRepository;
import com.crowdclock.repository.EventRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CrowdClockService {
    private final EventRepository eventRepository;
    private final CrowdZoneRepository zoneRepository;
    private final CrowdSnapshotRepository snapshotRepository;

    public CrowdClockService(EventRepository eventRepository, CrowdZoneRepository zoneRepository,
                             CrowdSnapshotRepository snapshotRepository) {
        this.eventRepository = eventRepository;
        this.zoneRepository = zoneRepository;
        this.snapshotRepository = snapshotRepository;
    }

    @Transactional(readOnly = true)
    public List<EventDto> listEvents() {
        return eventRepository.findAll().stream()
                .sorted(Comparator.comparing(Event::getEventDate)
                        .thenComparing(Event::getStartTime, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(EventDto::from).toList();
    }

    public EventDto createEvent(EventRequest request) {
        validateSchedule(request);
        Event event = eventRepository.save(new Event(request.name(), request.venue(), request.eventDate(),
                request.category(), request.organizingSchool(), request.startTime(), request.endTime(),
                request.expectedAttendance()));
        return EventDto.from(event);
    }

    public EventDto updateEvent(long eventId, EventRequest request) {
        validateSchedule(request);
        Event event = findEvent(eventId);
        event.updateDetails(request.name(), request.venue(), request.eventDate(), request.category(),
                request.organizingSchool(), request.startTime(), request.endTime(), request.expectedAttendance());
        return EventDto.from(eventRepository.save(event));
    }

    public void deleteEvent(long eventId) {
        eventRepository.delete(findEvent(eventId));
    }

    @Transactional(readOnly = true)
    public DashboardDto dashboard(long eventId) {
        Event event = findEvent(eventId);
        List<CrowdZone> zones = zoneRepository.findAllByEvent_IdOrderByNameAsc(eventId);
        List<ZoneDto> zoneDtos = zones.stream().map(ZoneDto::from).toList();
        List<AlertDto> alerts = buildAlerts(zoneDtos);

        int people = zones.stream().mapToInt(CrowdZone::getPeopleCount).sum();
        int capacity = zones.stream().mapToInt(CrowdZone::getCapacity).sum();
        int queued = zones.stream().mapToInt(CrowdZone::getQueueCount).sum();
        int avgWait = weightedWait(zones);
        LocalDateTime lastUpdated = zones.stream().map(CrowdZone::getUpdatedAt)
                .max(LocalDateTime::compareTo).orElse(event.getCreatedAt());

        List<SnapshotDto> history = new ArrayList<>(snapshotRepository
                .findTop36ByEvent_IdOrderByCapturedAtDesc(eventId).stream()
                .map(SnapshotDto::from).toList());
        java.util.Collections.reverse(history);

        return new DashboardDto(EventDto.from(event),
                new SummaryDto(people, capacity, capacity == 0 ? 0 : (int) Math.round(people * 100.0 / capacity),
                        queued, avgWait, zones.size(), alerts.size(), lastUpdated),
                zoneDtos, alerts, history);
    }

    public ZoneDto createZone(long eventId, ZoneRequest request) {
        Event event = findEvent(eventId);
        CrowdZone zone = new CrowdZone(request.name(), request.capacity(), 0, 0, 0);
        event.addZone(zone);
        zoneRepository.save(zone);
        recordSnapshot(event);
        return ZoneDto.from(zone);
    }

    public ZoneDto updateZone(long zoneId, ZoneUpdateRequest request) {
        CrowdZone zone = findZone(zoneId);
        zone.updateCounts(request.peopleCount(), request.queueCount(), request.waitMinutes());
        zoneRepository.save(zone);
        recordSnapshot(zone.getEvent());
        return ZoneDto.from(zone);
    }

    public void deleteZone(long zoneId) {
        CrowdZone zone = findZone(zoneId);
        Event event = zone.getEvent();
        event.removeZone(zone);
        zoneRepository.flush();
        recordSnapshot(event);
    }

    @Transactional(readOnly = true)
    public String exportCsv(long eventId) {
        Event event = findEvent(eventId);
        List<CrowdZone> zones = zoneRepository.findAllByEvent_IdOrderByNameAsc(eventId);
        StringBuilder csv = new StringBuilder("Event,Category,Organizing school,Venue,Date,Start,End,Expected attendance,Zone,People inside,Capacity,Occupancy %,Queue,Wait minutes,Status,Last updated\r\n");
        for (CrowdZone zone : zones) {
            ZoneDto dto = ZoneDto.from(zone);
            csv.append(csv(event.getName())).append(',').append(csv(event.getCategory())).append(',')
                    .append(csv(event.getOrganizingSchool())).append(',').append(csv(event.getVenue())).append(',')
                    .append(event.getEventDate()).append(',').append(event.getStartTime() == null ? "" : event.getStartTime())
                    .append(',').append(event.getEndTime() == null ? "" : event.getEndTime()).append(',')
                    .append(event.getExpectedAttendance() == null ? "" : event.getExpectedAttendance()).append(',')
                    .append(csv(zone.getName())).append(',')
                    .append(zone.getPeopleCount()).append(',').append(zone.getCapacity()).append(',')
                    .append(dto.occupancyPercent()).append(',').append(zone.getQueueCount()).append(',')
                    .append(zone.getWaitMinutes()).append(',').append(dto.status()).append(',')
                    .append(zone.getUpdatedAt()).append("\r\n");
        }
        return csv.toString();
    }

    public void recordSnapshot(Event event) {
        List<CrowdZone> zones = zoneRepository.findAllByEvent_IdOrderByNameAsc(event.getId());
        int people = zones.stream().mapToInt(CrowdZone::getPeopleCount).sum();
        int queued = zones.stream().mapToInt(CrowdZone::getQueueCount).sum();
        int avgWait = weightedWait(zones);
        CrowdSnapshot snapshot = new CrowdSnapshot(people, queued, avgWait, LocalDateTime.now());
        event.addSnapshot(snapshot);
        snapshotRepository.save(snapshot);
    }

    private List<AlertDto> buildAlerts(List<ZoneDto> zones) {
        List<AlertDto> alerts = new ArrayList<>();
        for (ZoneDto zone : zones) {
            if (zone.occupancyPercent() >= 100) {
                alerts.add(new AlertDto(zone.id() + "-capacity", "critical", "Capacity reached",
                        zone.peopleCount() + " people in a " + zone.capacity() + " person area", zone.name()));
            } else if (zone.occupancyPercent() >= 80) {
                alerts.add(new AlertDto(zone.id() + "-capacity", "warning", "Area is getting busy",
                        zone.occupancyPercent() + "% of capacity is in use", zone.name()));
            }
            if (zone.queueCount() > 0 && zone.waitMinutes() >= 20) {
                alerts.add(new AlertDto(zone.id() + "-wait", "warning", "Long queue",
                        zone.queueCount() + " people waiting · about " + zone.waitMinutes() + " min", zone.name()));
            }
        }
        return alerts;
    }

    private int weightedWait(List<CrowdZone> zones) {
        int queue = zones.stream().mapToInt(CrowdZone::getQueueCount).sum();
        if (queue == 0) return 0;
        long weightedTotal = zones.stream().mapToLong(z -> (long) z.getQueueCount() * z.getWaitMinutes()).sum();
        return (int) Math.round(weightedTotal / (double) queue);
    }

    private Event findEvent(long id) {
        return eventRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Event not found"));
    }

    private CrowdZone findZone(long id) {
        return zoneRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Zone not found"));
    }

    private void validateSchedule(EventRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new IllegalArgumentException("End time must be later than start time.");
        }
    }

    private String csv(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
