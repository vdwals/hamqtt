package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.devices.AbstractCommandEntity;
import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.entities.RawEntity;
import de.vdw.it.hamqtt.utils.JsonUtils;
import de.vdw.it.hamqtt.utils.TopicUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Singleton;
import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Singleton
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ConfigGenerator {
  static final String CONFIG_TOPIC = "config";

  TopicGenerator topicGeneratorService;

  String discoveryTopic;

  public String getFullCommandTopic(AbstractCommandEntity commandEntity) {
    String fullTopic = getFullTopic(commandEntity);

    String commandTopic = TopicUtils.removeRelativeTopic(commandEntity.getCommandTopic());

    return TopicUtils.buildTopic(fullTopic, commandTopic);
  }

  public String getFullTopic(AbstractEntity entity) {
    return this.topicGeneratorService.getFullTopic(
        entity.getClassName().toString(), entity.getDevice().getNodeId());
  }

  private String getConfigJson(AbstractEntity entity) throws JsonProcessingException {
    @SuppressWarnings("unchecked")
    Map<String, Object> map = JsonUtils.jsonMapper.convertValue(entity, Map.class);
    map.put("~", getFullTopic(entity));

    return JsonUtils.jsonMapper.writeValueAsString(map);
  }

  public Map<String, byte[]> getConfigs(Device device) {
    return device.getEntities().stream()
        .filter(entity -> !(entity instanceof RawEntity))
        .map(
            entity -> {
              String topic = getConfigTopic(entity);

              try {
                String config = getConfigJson(entity);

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

  private String getConfigTopic(AbstractEntity config) {
    return TopicUtils.buildTopic(
        discoveryTopic,
        config.getClassName().toString(),
        config.getDevice().getNodeId(),
        config.getObjectId(),
        CONFIG_TOPIC);
  }
}
