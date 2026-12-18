package com.crowdclock.api;

import com.crowdclock.domain.CrowdSnapshot;
import com.crowdclock.domain.CrowdZone;
import com.crowdclock.domain.Event;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class ApiModels {
    private ApiModels() { }

    public record EventRequest(
            @NotBlank @jakarta.validation.constraints.Size(max = 120) String name,
            @NotBlank @jakarta.validation.constraints.Size(max = 160) String venue,
            @NotNull LocalDate eventDate,
            @NotBlank @jakarta.validation.constraints.Size(max = 48) String category,
            @NotBlank @jakarta.validation.constraints.Size(max = 140) String organizingSchool,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull @Min(1) @Max(1000000) Integer expectedAttendance) { }

    public record ZoneRequest(
            @NotBlank @jakarta.validation.constraints.Size(max = 100) String name,
            @Min(1) @Max(100000) int capacity) { }

    public record ZoneUpdateRequest(
            @Min(0) @Max(100000) int peopleCount,
            @Min(0) @Max(100000) int queueCount,
            @Min(0) @Max(720) int waitMinutes) { }

    public record EventDto(Long id, String name, String venue, LocalDate eventDate, String category,
                           String organizingSchool, LocalTime startTime, LocalTime endTime,
                           Integer expectedAttendance, String scheduleStatus) {
        public static EventDto from(Event event) {
            return new EventDto(event.getId(), event.getName(), event.getVenue(), event.getEventDate(),
                    event.getCategory(), event.getOrganizingSchool(), event.getStartTime(), event.getEndTime(),
                    event.getExpectedAttendance(), scheduleStatus(event));
        }

        private static String scheduleStatus(Event event) {
            if (event.getStartTime() == null || event.getEndTime() == null) return "SCHEDULE TBD";
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime start = event.getEventDate().atTime(event.getStartTime());
            LocalDateTime end = event.getEventDate().atTime(event.getEndTime());
            if (now.isBefore(start)) return "UPCOMING";
            if (now.isAfter(end)) return "COMPLETED";
            return "LIVE NOW";
        }
    }

    public record ZoneDto(Long id, String name, int capacity, int peopleCount, int queueCount,
                          int waitMinutes, int occupancyPercent, String status, LocalDateTime updatedAt) {
        public static ZoneDto from(CrowdZone zone) {
            int occupancy = (int) Math.round(zone.getPeopleCount() * 100.0 / zone.getCapacity());
            String status = occupancy >= 100 ? "CRITICAL" : occupancy >= 80 ? "BUSY" : "STEADY";
            return new ZoneDto(zone.getId(), zone.getName(), zone.getCapacity(), zone.getPeopleCount(),
                    zone.getQueueCount(), zone.getWaitMinutes(), occupancy, status, zone.getUpdatedAt());
        }
    }

    public record SummaryDto(int peopleInside, int totalCapacity, int occupancyPercent, int queuedPeople,
                             int averageWaitMinutes, int monitoredZones, int alertCount,
                             LocalDateTime lastUpdated) { }

    public record AlertDto(String id, String level, String title, String detail, String zoneName) { }

    public record SnapshotDto(LocalDateTime capturedAt, int peopleInside, int queuedPeople, int averageWaitMinutes) {
        public static SnapshotDto from(CrowdSnapshot snapshot) {
            return new SnapshotDto(snapshot.getCapturedAt(), snapshot.getPeopleInside(),
                    snapshot.getQueuedPeople(), snapshot.getAverageWaitMinutes());
        }
    }

    public record DashboardDto(EventDto event, SummaryDto summary, List<ZoneDto> zones,
                               List<AlertDto> alerts, List<SnapshotDto> history) { }
}
