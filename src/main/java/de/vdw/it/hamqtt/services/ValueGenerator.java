package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.availability.Availability;
import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.utils.JsonUtils;
import java.util.AbstractMap;
import java.util.AbstractMap.SimpleEntry;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

@Slf4j
@RequiredArgsConstructor
public class ValueGenerator {
  private final TopicGenerator topicGenerator;

  @SuppressWarnings("unchecked")
  private void createTopicMap(
      Device device,
      String valueTopic,
      Map<String, Object> valueMaps,
      AbstractEntity sensor,
      String value) {
    String fullStateTopic =
        this.topicGenerator.getFullStateTopic(valueTopic, sensor, device.getNodeId());

    if (StringUtils.isNotBlank(value)) {
      valueMaps.put(fullStateTopic, Availability.ONLINE);

      Map<String, String> valueMap = new HashMap<>();
      String fullDataTopic =
          this.topicGenerator.getFullDataTopic(valueTopic, sensor, device.getNodeId());
      valueMap =
          ObjectUtils.defaultIfNull(
              (Map<String, String>) valueMaps.putIfAbsent(fullDataTopic, valueMap), valueMap);
      valueMap.put(sensor.getObjectId(), value);

    } else {
      valueMaps.put(fullStateTopic, Availability.OFFLINE);
    }
  }

  private SimpleEntry<String, String> createValueEntry(Entry<String, Object> entry) {
    try {
      return new AbstractMap.SimpleEntry<>(
          entry.getKey(), JsonUtils.jsonMapper.writeValueAsString(entry.getValue()));
    } catch (JsonProcessingException e) {
      log.error(e.getMessage(), e);
    }
    return null;
  }

  public Map<String, String> getValues(Device device, String valueTopic) {
    Map<String, Object> valueMaps = new HashMap<>();
    device.getEntityMap()
          .forEach(
            (sensor, value) -> {
              createTopicMap(device, valueTopic, valueMaps, sensor, value);
            });

    return valueMaps
        .entrySet()
        .stream()
        .map(this::createValueEntry)
        .filter(Objects::nonNull)
        .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
  }
}
