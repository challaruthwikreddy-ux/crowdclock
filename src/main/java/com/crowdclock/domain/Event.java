package com.crowdclock.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "crowd_events")
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 160)
    private String venue;

    @Column(nullable = false)
    private LocalDate eventDate;

    @Column(length = 48)
    private String category = "Campus event";

    @Column(length = 140)
    private String organizingSchool = "University-wide";

    private LocalTime startTime;

    private LocalTime endTime;

    private Integer expectedAttendance;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CrowdZone> zones = new ArrayList<>();

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CrowdSnapshot> snapshots = new ArrayList<>();

    protected Event() { }

    public Event(String name, String venue, LocalDate eventDate) {
        this(name, venue, eventDate, "Campus event", "University-wide", null, null, null);
    }

    public Event(String name, String venue, LocalDate eventDate, String category, String organizingSchool,
                 LocalTime startTime, LocalTime endTime, Integer expectedAttendance) {
        this.name = name.trim();
        this.venue = venue.trim();
        this.eventDate = eventDate;
        this.category = category == null ? "Campus event" : category.trim();
        this.organizingSchool = organizingSchool == null ? "University-wide" : organizingSchool.trim();
        this.startTime = startTime;
        this.endTime = endTime;
        this.expectedAttendance = expectedAttendance;
    }

    public void addZone(CrowdZone zone) {
        zones.add(zone);
        zone.setEvent(this);
    }

    public void addSnapshot(CrowdSnapshot snapshot) {
        snapshots.add(snapshot);
        snapshot.setEvent(this);
    }

    public void removeZone(CrowdZone zone) {
        zones.remove(zone);
    }

    public void updateDetails(String name, String venue, LocalDate eventDate, String category,
                              String organizingSchool, LocalTime startTime, LocalTime endTime,
                              Integer expectedAttendance) {
        this.name = name.trim();
        this.venue = venue.trim();
        this.eventDate = eventDate;
        this.category = category.trim();
        this.organizingSchool = organizingSchool.trim();
        this.startTime = startTime;
        this.endTime = endTime;
        this.expectedAttendance = expectedAttendance;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getVenue() { return venue; }
    public LocalDate getEventDate() { return eventDate; }
    public String getCategory() { return category == null ? "Campus event" : category; }
    public String getOrganizingSchool() { return organizingSchool == null ? "University-wide" : organizingSchool; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public Integer getExpectedAttendance() { return expectedAttendance; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<CrowdZone> getZones() { return zones; }
}
