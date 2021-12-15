package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.EnumValue;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.utils.JsonUtils;
import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.AbstractMap.SimpleEntry;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.inject.Singleton;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Value
@Singleton
public class ValueGenerator {
  TopicGenerator topicGenerator;

  @SuppressWarnings("unchecked")
  /* Add data and status objects to valueMaps associated with their topic. */
  private void createTopicMap(
      String pathId,
      Map<String, Object> valueMaps,
      Map<String, Object> valueMap
  ) {
    String fullStateTopic = this.topicGenerator.getFullAvailabilityTopic(pathId);

    if (valueMap != null && !valueMap.isEmpty()) {
      valueMaps.put(fullStateTopic,
          AvailabilityEnum.ONLINE);

      String fullDataTopic = this.topicGenerator.getFullDataTopic(pathId);

      if (valueMaps.containsKey(fullDataTopic)) {
        Object entry = valueMaps.get(fullDataTopic);
        if (entry instanceof Map) {
          Map<String, Object> entryMap = (Map<String, Object>) entry;
          entryMap.putAll(valueMap);
        }
      } else {
        valueMaps.put(fullDataTopic,
            valueMap);
      }

    } else {
      valueMaps.put(fullStateTopic,
          AvailabilityEnum.OFFLINE);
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
      log.error(e.getMessage(),
          e);
    }
    return null;
  }

  public Map<String, byte[]> getValueMessages(Collection<Device> devices) {
    return devices.stream()
        .map(device -> {
          Map<String, Object> valueMaps = new HashMap<>();
          createTopicMap(device.getNodeId(),
              valueMaps,
              device.getEntityValues());

          return valueMaps.entrySet()
              .stream()
              .map(this::createValueEntry)
              .filter(Objects::nonNull)
              .collect(Collectors.toMap(Entry::getKey,
                  Entry::getValue));
        })
        .map(Map::entrySet)
        .flatMap(Set::stream)
        .collect(Collectors.toMap(Map.Entry::getKey,
            Map.Entry::getValue));
  }
}
