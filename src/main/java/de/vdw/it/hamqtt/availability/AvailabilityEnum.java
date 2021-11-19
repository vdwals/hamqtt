package de.vdw.it.hamqtt.availability;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public enum AvailabilityEnum {
    ONLINE("online"),
    OFFLINE("offline");
    
    @Getter private final String value;
}
