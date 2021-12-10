package de.vdw.it.hamqtt.devices;


public enum Payload {
    ON,
    OFF;
    
    public String toString() {
        return name();
    }
}
