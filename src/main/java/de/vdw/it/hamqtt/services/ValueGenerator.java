package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.EnumValue;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.AbstractMap.SimpleEntry;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
public class ValueGenerator {
  private final TopicGenerator topicGenerator;

  @SuppressWarnings("unchecked")
  /** Add data and status objects to valueMaps associated with their topic. */
  private void createTopicMap(
      String pathId,
      String valueTopic,
      Map<String, Object> valueMaps,
      EntityClass className,
      Map<String, Object> valueMap) {
    String fullStateTopic =
        this.topicGenerator.getFullAvailabilityTopic(valueTopic, className.toString(), pathId);

    if (valueMap != null && !valueMap.isEmpty()) {
      valueMaps.put(fullStateTopic, AvailabilityEnum.ONLINE);

      String fullDataTopic =
          this.topicGenerator.getFullDataTopic(valueTopic, className.toString(), pathId);

      if (valueMaps.containsKey(fullDataTopic)) {
        Object entry = valueMaps.get(fullDataTopic);
        if (entry instanceof Map) {
          Map<String, Object> entryMap = (Map<String, Object>) entry;
          entryMap.putAll(valueMap);
        }
      } else {
        valueMaps.put(fullDataTopic, valueMap);
      }

    } else {
      valueMaps.put(fullStateTopic, AvailabilityEnum.OFFLINE);
    }
  }

  private SimpleEntry<String, byte[]> createValueEntry(Entry<String, Object> entry) {
    try {
      String value;
      if (entry.getValue() instanceof EnumValue) {
        value = ((AvailabilityEnum) entry.getValue()).toString();
      } else {
        value = JsonUtils.jsonMapper.writeValueAsString(entry.getValue());
      }

      return new AbstractMap.SimpleEntry<>(entry.getKey(), value.getBytes(StandardCharsets.UTF_8));
    } catch (JsonProcessingException e) {
      log.error(e.getMessage(), e);
    }
    return null;
  }

  public Map<String, byte[]> getValues(Device device, String valueTopic) {
    Map<String, Object> valueMaps = new HashMap<>();
    device
        .getEntities()
        .forEach(
            entity ->
                createTopicMap(
                    device.getNodeId(),
                    valueTopic,
                    valueMaps,
                    entity.getClassName(),
                    device.getEntityValues()));

    return valueMaps.entrySet().stream()
        .map(this::createValueEntry)
        .filter(Objects::nonNull)
        .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
  }
}
