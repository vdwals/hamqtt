package de.vdw.it.hamqtt.devices;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public enum EntityClass {
    BINARY_SENSOR("binary_sensor"),
    SENSOR("sensor"),
    SWITCH("switch");
    
    @Getter
    private String className;
    
    public String toString() {
        return className;
    }
}
