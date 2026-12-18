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
import java.time.LocalDateTime;

@Entity
@Table(name = "crowd_snapshots")
public class CrowdSnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private int peopleInside;

    @Column(nullable = false)
    private int queuedPeople;

    @Column(nullable = false)
    private int averageWaitMinutes;

    @Column(nullable = false)
    private LocalDateTime capturedAt;

    protected CrowdSnapshot() { }

    public CrowdSnapshot(int peopleInside, int queuedPeople, int averageWaitMinutes, LocalDateTime capturedAt) {
        this.peopleInside = peopleInside;
        this.queuedPeople = queuedPeople;
        this.averageWaitMinutes = averageWaitMinutes;
        this.capturedAt = capturedAt;
    }

    public void setEvent(Event event) { this.event = event; }
    public Long getId() { return id; }
    public int getPeopleInside() { return peopleInside; }
    public int getQueuedPeople() { return queuedPeople; }
    public int getAverageWaitMinutes() { return averageWaitMinutes; }
    public LocalDateTime getCapturedAt() { return capturedAt; }
}
