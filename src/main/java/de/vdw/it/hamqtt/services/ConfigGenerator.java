package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.raw.RawEntity;
import de.vdw.it.hamqtt.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Slf4j
public class ConfigGenerator {
  private static final String CONFIG_TOPIC = "config";

  private final TopicGenerator topicGeneratorService;

  public String getFullTopic(String baseTopic, AbstractEntity entity) {
    return this.topicGeneratorService.getFullTopic(
        baseTopic, entity.getClassName().toString(), entity.getDevice().getNodeId());
  }

  private String getConfigJson(String baseTopic, AbstractEntity entity)
      throws JsonProcessingException {
    @SuppressWarnings("unchecked")
    Map<String, Object> map = JsonUtils.jsonMapper.convertValue(entity, Map.class);
    map.put("~", getFullTopic(baseTopic, entity));

    return JsonUtils.jsonMapper.writeValueAsString(map);
  }

  public Map<String, byte[]> getConfigs(Device device, String discoveryTopic, String baseTopic) {
    return device.getEntities().stream()
        .filter(entity -> !(entity instanceof RawEntity))
        .map(
            entity -> {
              String topic =
                  getConfigTopic(discoveryTopic, entity, device.getNodeId(), entity.getObjectId());

              try {
                String config = getConfigJson(baseTopic, entity);

                log.debug("Config generated: {} = {}", topic, config);
                return new AbstractMap.SimpleEntry<>(
                    topic, config.getBytes(StandardCharsets.UTF_8));
              } catch (JsonProcessingException e) {
                log.error(e.getMessage(), e);
              }

              return null;
            })
        .filter(Objects::nonNull)
        .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
  }

  private String getConfigTopic(
      String discoveryTopic, AbstractEntity entity, String nodeId, String objectId) {
    return TopicGenerator.buildTopic(
        List.of(discoveryTopic, entity.getClassName().toString(), nodeId, objectId, CONFIG_TOPIC));
  }
}
