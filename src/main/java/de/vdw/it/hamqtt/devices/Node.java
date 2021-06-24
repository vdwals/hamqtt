package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.utils.JsonUtils;
import java.util.AbstractMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.Builder;
import lombok.Data;
import lombok.NonNull;
import lombok.extern.jackson.Jacksonized;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

@Builder
@Jacksonized
@Data
@Slf4j
public class Node {
  @JsonIgnore @NonNull String nodeId;

  @Builder.Default Map<AbstractSensor, String> sensorMap = new HashMap<>();

  public void addSensor(AbstractSensor sensorDto) {
    this.sensorMap.put(sensorDto, "");
  }

  private String getConfigJson(String baseTopic, AbstractSensor device)
      throws JsonProcessingException {
    @SuppressWarnings("unchecked")
    Map<String, Object> map = JsonUtils.jsonMapper.convertValue(device, Map.class);
    map.put("~", getFullStateTopic(baseTopic, device));

    return JsonUtils.jsonMapper.writeValueAsString(map);
  }

  public Map<String, String> getConfigs(String discoveryTopic, String baseTopic) {
    return this.sensorMap
        .entrySet()
        .stream()
        .map(
            entry -> {
              String topic = getConfigTopic(discoveryTopic, entry.getKey());
              String config = null;
              try {
                config = getConfigJson(baseTopic, entry.getKey());
              } catch (JsonProcessingException e) {
                log.error(e.getMessage(), e);
              }

              return new AbstractMap.SimpleEntry<>(topic, config);
            })
        .filter(entry -> entry.getValue() != null)
        .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
  }

  private String getConfigTopic(String discoveryTopic, AbstractSensor device) {
    return String.format(
        "%s/%s/%s/%s/config", discoveryTopic, device.getClassName(), this.nodeId, device.objectId);
  }

  private String getFullStateTopic(String baseTopic, AbstractSensor device) {
    return String.format("%s/%s", baseTopic, this.nodeId);
  }

  public Map<String, String> getValues(String baseTopic) {
    Map<String, Map<String, String>> valueMaps = new HashMap<>();
    this.sensorMap.forEach(
        (sensor, value) -> {
          if (StringUtils.isNotBlank(value)) {
            String fullStateTopic = getFullStateTopic(baseTopic, sensor);
            valueMaps.putIfAbsent(fullStateTopic, new HashMap<>());
            valueMaps.get(fullStateTopic).put(sensor.objectId, value);
          }
        });

    return valueMaps
        .entrySet()
        .stream()
        .map(
            entry -> {
              try {
                return new AbstractMap.SimpleEntry<>(
                    entry.getKey(), JsonUtils.jsonMapper.writeValueAsString(entry.getValue()));
              } catch (JsonProcessingException e) {
                log.error(e.getMessage(), e);
              }
              return null;
            })
        .filter(Objects::nonNull)
        .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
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
