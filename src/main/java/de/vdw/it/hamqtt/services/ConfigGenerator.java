package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.utils.JsonUtils;

import java.util.AbstractMap;
import java.util.Arrays;
import java.util.List;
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
    
    private String getConfigJson(String baseTopic, AbstractEntity entity, String nodeId) throws
            JsonProcessingException {
        @SuppressWarnings("unchecked") Map<String, Object> map = JsonUtils.jsonMapper.convertValue(
                entity,
                Map.class);
        map.put("~",
                this.topicGeneratorService.getFullTopic(baseTopic, entity.getClassName(), nodeId));
        
        return JsonUtils.jsonMapper.writeValueAsString(map);
    }
    
    public Map<String, String> getConfigs(Device device, String discoveryTopic, String baseTopic) {
        return device.getEntityMap()
                     .entrySet()
                     .stream()
                     .map(entry -> {
                         String topic = getConfigTopic(discoveryTopic,
                                                       entry.getKey(),
                                                       device.getNodeId());
                         String config = null;
                         try {
                             config = getConfigJson(baseTopic, entry.getKey(), device.getNodeId());
                         } catch (JsonProcessingException e) {
                             log.error(e.getMessage(), e);
                         }
            
                         return new AbstractMap.SimpleEntry<>(topic, config);
                     })
                     .filter(entry -> entry.getValue() != null)
                     .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
    }
    
    private String getConfigTopic(String discoveryTopic, AbstractEntity device, String nodeId) {
        return TopicGenerator.buildTopic(List.of(discoveryTopic,
                                                 device.getClassName(),
                                                 nodeId,
                                                 device.getObjectId(),
                                                 CONFIG_TOPIC));
    }
}
