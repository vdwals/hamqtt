package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.devices.AbstractSensor;
import de.vdw.it.hamqtt.devices.Node;
import de.vdw.it.hamqtt.utils.JsonUtils;
import java.util.AbstractMap;
import java.util.Arrays;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Slf4j
public class ConfigGenerator {
  private static final String CONFIG_TOPIC = "config";

  private final TopicGenerator topicGeneratorService;

  private String getConfigJson(String baseTopic, AbstractSensor device, String nodeId)
      throws JsonProcessingException {
    @SuppressWarnings("unchecked")
    Map<String, Object> map = JsonUtils.jsonMapper.convertValue(device, Map.class);
    map.put("~", this.topicGeneratorService.getFullStateTopic(baseTopic, device, nodeId));

    return JsonUtils.jsonMapper.writeValueAsString(map);
  }

  public Map<String, String> getConfigs(Node node, String discoveryTopic, String baseTopic) {
    return node.getSensorMap()
        .entrySet()
        .stream()
        .map(
            entry -> {
              String topic = getConfigTopic(discoveryTopic, entry.getKey(), node.getNodeId());
              String config = null;
              try {
                config = getConfigJson(baseTopic, entry.getKey(), node.getNodeId());
              } catch (JsonProcessingException e) {
                log.error(e.getMessage(), e);
              }

              return new AbstractMap.SimpleEntry<>(topic, config);
            })
        .filter(entry -> entry.getValue() != null)
        .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
  }

  private String getConfigTopic(String discoveryTopic, AbstractSensor device, String nodeId) {
    return this.topicGeneratorService.buildTopic(
        Arrays.asList(
            discoveryTopic, device.getClassName(), nodeId, device.getObjectId(), CONFIG_TOPIC));
  }
}
