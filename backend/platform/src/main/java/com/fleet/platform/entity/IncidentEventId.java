package com.fleet.platform.entity;

import java.io.Serializable;
import java.util.Objects;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class IncidentEventId implements Serializable {

    private Long incidentId;
    private Long eventId;


    public IncidentEventId(Long incidentId, Long eventId) {
        this.incidentId = incidentId;
        this.eventId = eventId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IncidentEventId other)) return false;
        return Objects.equals(incidentId, other.incidentId) && Objects.equals(eventId, other.eventId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(incidentId, eventId);

    }
}