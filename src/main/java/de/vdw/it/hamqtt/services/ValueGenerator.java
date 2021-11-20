package de.vdw.it.hamqtt.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.utils.JsonUtils;

import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.AbstractMap.SimpleEntry;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class ValueGenerator {
    private final TopicGenerator topicGenerator;
    
    @SuppressWarnings("unchecked")
    /**
     * Add data and status objects to valueMaps associated with their topic.
     */ private void createTopicMap(String nodeId,
                                    String valueTopic,
                                    Map<String, Object> valueMaps,
                                    String className,
                                    String key,
                                    Object value) {
        String fullStateTopic = this.topicGenerator.getFullStateTopic(valueTopic,
                                                                      className,
                                                                      nodeId);
        
        if (value != null) {
            valueMaps.put(fullStateTopic, AvailabilityEnum.ONLINE);
            
            Map<String, Object> valueMap = new HashMap<>();
            String fullDataTopic = this.topicGenerator.getFullDataTopic(valueTopic,
                                                                        className,
                                                                        nodeId);
            valueMap = Objects.requireNonNullElse((Map<String, Object>) valueMaps.putIfAbsent(
                    fullDataTopic,
                    valueMap), valueMap);
            valueMap.put(key, value);
            
        } else {
            valueMaps.put(fullStateTopic, AvailabilityEnum.OFFLINE);
        }
    }
    
    private SimpleEntry<String, byte[]> createValueEntry(Entry<String, Object> entry) {
        try {
            String value;
            if (entry.getValue() instanceof AvailabilityEnum) {
                value = ((AvailabilityEnum) entry.getValue()).name().toLowerCase();
            } else {
                value = JsonUtils.jsonMapper.writeValueAsString(entry.getValue());
            }
            
            return new AbstractMap.SimpleEntry(entry.getKey(),
                                               value.getBytes(StandardCharsets.UTF_8));
        } catch (JsonProcessingException e) {
            log.error(e.getMessage(), e);
        }
        return null;
    }
    
    public Map<String, byte[]> getValues(Device device, String valueTopic) {
        Map<String, Object> valueMaps = new HashMap<>();
        device.getEntityMap().forEach((sensor, value) -> {
            createTopicMap(device.getNodeId(),
                           valueTopic,
                           valueMaps,
                           sensor.getClassName(),
                           sensor.getObjectId(),
                           value);
        });
        device.getRawValueMap().forEach((className, valueMap) -> {
            valueMap.forEach((key, value) -> {
                createTopicMap(device.getNodeId(), valueTopic, valueMaps, className, key, value);
            });
        });
        
        return valueMaps.entrySet()
                        .stream()
                        .map(this::createValueEntry)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toMap(Entry::getKey, Entry::getValue));
    }
}
