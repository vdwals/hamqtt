package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.availability.Availability;
import de.vdw.it.hamqtt.devices.AbstractSensor;
import de.vdw.it.hamqtt.devices.Node;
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
      Node node,
      String valueTopic,
      Map<String, Object> valueMaps,
      AbstractSensor sensor,
      String value) {
    String fullStateTopic =
        this.topicGenerator.getFullStateTopic(valueTopic, sensor, node.getNodeId());

    if (StringUtils.isNotBlank(value)) {
      valueMaps.put(fullStateTopic, Availability.ONLINE);

      Map<String, String> valueMap = new HashMap<>();
      String fullDataTopic =
          this.topicGenerator.getFullDataTopic(valueTopic, sensor, node.getNodeId());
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

  public Map<String, String> getValues(Node node, String valueTopic) {
    Map<String, Object> valueMaps = new HashMap<>();
    node.getSensorMap()
        .forEach(
            (sensor, value) -> {
              createTopicMap(node, valueTopic, valueMaps, sensor, value);
            });

    return valueMaps
        .entrySet()
        .stream()
        .map(this::createValueEntry)
        .filter(Objects::nonNull)
        .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
  }
}
