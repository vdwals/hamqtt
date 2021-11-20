package de.vdw.it.hamqtt.devices;

import java.util.HashMap;
import java.util.Map;

import lombok.*;

@Value
@RequiredArgsConstructor
public class Device {
    private final String nodeId;
    
    private final DeviceInformation deviceInformation;
    
    public Device(String nodeId) {
        this.nodeId            = nodeId;
        this.deviceInformation = null;
    }
    
    private final Map<AbstractEntity, Object> entityMap = new HashMap<>();
    
    private final Map<String, Map<String, Object>> rawValueMap = new HashMap<>();
    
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
    
    public void updateRawValue(String className, String key, Object value) {
        if (!rawValueMap.containsKey(className)) {
            rawValueMap.put(className, new HashMap<>());
        }
        
        rawValueMap.get(className).put(key, value);
    }
}
