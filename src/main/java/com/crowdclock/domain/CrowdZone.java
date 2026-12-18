package com.crowdclock.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;

@Entity
@Table(name = "crowd_zones")
public class CrowdZone {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private int peopleCount;

    @Column(nullable = false)
    private int queueCount;

    @Column(nullable = false)
    private int waitMinutes;

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Version
    private long version;

    protected CrowdZone() { }

    public CrowdZone(String name, int capacity, int peopleCount, int queueCount, int waitMinutes) {
        this.name = name.trim();
        this.capacity = capacity;
        this.peopleCount = peopleCount;
        this.queueCount = queueCount;
        this.waitMinutes = waitMinutes;
    }

    public void updateCounts(int peopleCount, int queueCount, int waitMinutes) {
        this.peopleCount = peopleCount;
        this.queueCount = queueCount;
        this.waitMinutes = waitMinutes;
        this.updatedAt = LocalDateTime.now();
    }

    public void setEvent(Event event) { this.event = event; }
    public Long getId() { return id; }
    public Event getEvent() { return event; }
    public String getName() { return name; }
    public int getCapacity() { return capacity; }
    public int getPeopleCount() { return peopleCount; }
    public int getQueueCount() { return queueCount; }
    public int getWaitMinutes() { return waitMinutes; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
