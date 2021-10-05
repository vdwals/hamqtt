package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.HashMap;
import java.util.Map;

import lombok.NonNull;
import lombok.Value;

@Value
public class Node {
    @JsonIgnore
    @NonNull String nodeId;

    Map<AbstractItem, String> sensorMap = new HashMap<>();

    public void addItem(AbstractItem sensorDto) {
        this.sensorMap.put(sensorDto, "");
    }

    public void updateValue(String objectId, String value) {
        this.sensorMap
                .keySet()
                .stream()
                .filter(sensor -> sensor.objectId.equals(objectId))
                .findFirst()
                .ifPresent(
                        sensor -> {
                            this.sensorMap.put(sensor, value);
                        });
    }
}
