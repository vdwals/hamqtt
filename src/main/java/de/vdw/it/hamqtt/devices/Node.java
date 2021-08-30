package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.HashMap;
import java.util.Map;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;
import lombok.extern.jackson.Jacksonized;

@Builder
@Jacksonized
@Data
public class Node {
  @JsonIgnore @NonNull String nodeId;

  @Builder.Default Map<AbstractSensor, String> sensorMap = new HashMap<>();

  public void addSensor(AbstractSensor sensorDto) {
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
