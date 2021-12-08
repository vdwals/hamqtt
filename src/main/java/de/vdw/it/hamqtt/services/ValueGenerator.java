package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.EnumValue;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.utils.JsonUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Singleton;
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
@Singleton
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ValueGenerator {
  TopicGenerator topicGenerator;

  @SuppressWarnings("unchecked")
  /* Add data and status objects to valueMaps associated with their topic. */
  private void createTopicMap(
      String pathId,
      Map<String, Object> valueMaps,
      EntityClass className,
      Map<String, Object> valueMap) {
    String fullStateTopic =
        this.topicGenerator.getFullAvailabilityTopic(className.toString(), pathId);

    if (valueMap != null && !valueMap.isEmpty()) {
      valueMaps.put(fullStateTopic, AvailabilityEnum.ONLINE);

      String fullDataTopic = this.topicGenerator.getFullDataTopic(className.toString(), pathId);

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

  public Map<String, byte[]> getValues(Device device) {
    Map<String, Object> valueMaps = new HashMap<>();
    device
        .getEntities()
        .forEach(
            entity ->
                createTopicMap(
                    device.getNodeId(),
                    valueMaps,
                    entity.getClassName(),
                    device.getEntityValues()));

    return valueMaps.entrySet().stream()
        .map(this::createValueEntry)
        .filter(Objects::nonNull)
        .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
  }
}
