package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.HashMap;
import java.util.Map;

import lombok.NonNull;
import lombok.Value;

@Value
public class Device {
    @JsonIgnore
    @NonNull String nodeId;
    
    Map<AbstractEntity, String> entityMap = new HashMap<>();
    
    public void addItem(AbstractEntity sensorDto) {
        this.entityMap.put(sensorDto, "");
    }
    
    public void updateValue(String objectId, String value) {
        this.entityMap.keySet()
                      .stream()
                      .filter(sensor -> sensor.objectId.equals(objectId))
                      .findFirst()
                      .ifPresent(sensor -> {
                          this.entityMap.put(sensor, value);
                      });
    }
}
