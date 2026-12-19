package com.fleet.platform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "incident_events")
@IdClass(IncidentEventId.class)
@Getter
@Setter

@NoArgsConstructor
public class IncidentEvent {

    @Id
    @Column(name = "incident_id")
    private Long incidentId;

    @Id
    @Column(name = "event_id")
    private Long eventId;

    public IncidentEvent(Long incidentId, Long eventId) {
        this.incidentId = incidentId;
        this.eventId = eventId;
    }
}