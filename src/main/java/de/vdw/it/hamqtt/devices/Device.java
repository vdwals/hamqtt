package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.HashMap;
import java.util.Map;

import lombok.*;

@RequiredArgsConstructor
public class Device {
    @JsonIgnore
    @NonNull
    @Getter
    private String nodeId;
    
    @JsonIgnore
    @Getter
    private DeviceInformation deviceInformation;
    
    public Device(String nodeId, DeviceInformation deviceInformation) {
        this.nodeId = nodeId;
        this.deviceInformation = deviceInformation;
    }
    
    @Getter
    Map<AbstractEntity, Object> entityMap = new HashMap<>();
    
    public void addEntity(AbstractEntity sensorDto) {
        this.entityMap.put(sensorDto, "");
    }
    
    public void updateValue(String objectId, Object value) {
        this.entityMap.keySet()
                      .stream()
                      .filter(sensor -> sensor.getObjectId().equals(objectId))
                      .findFirst()
                      .ifPresent(sensor -> {
                          this.entityMap.put(sensor, value);
                      });
    }
}
