package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.ICommandListener;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.entities.AbstractCommandEntity;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;

import javax.inject.Singleton;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Value
@Singleton
public class CommandService {

  public void commandReceived(String topic, byte[] payload) {
    Map<String, List<ICommandListener>> topicMap = getTopicMap();

    CollectionUtils.emptyIfNull(topicMap.get(topic))
        .forEach(
            listener -> {
              log.debug("Publish message to listener.");
              log.trace("Listener: {}", listener);
              listener.received(topic, payload);
            });
  }

  ConfigGenerator configGenerator;

  List<ICommandListener> commandListeners = new LinkedList<>();

  public void addCommandListener(ICommandListener commandListener) {
    commandListeners.add(commandListener);
  }

  public Set<String> getCommandTopicsFromDevice(Device device) {
    if (device == null) {
      return Collections.emptySet();
    }
    return device
        .getAvailabilityEntityStream()
        .filter(entity -> entity instanceof AbstractCommandEntity)
        .map(entity -> (AbstractCommandEntity) entity)
        .map(configGenerator::getFullCommandTopic)
        .collect(Collectors.toSet());
  }

  public Map<String, List<ICommandListener>> getTopicMap() {
    Map<String, List<ICommandListener>> topicsMap = new HashMap<>();

    // Reduce device to entities
    Map<ICommandListener, List<AbstractCommandEntity>> entityMap =
        commandListeners.stream()
            .collect(
                Collectors.toMap(
                    cl -> cl,
                    cl ->
                        cl.getDevices().stream()
                            .flatMap(Device::getAvailabilityEntityStream)
                            .filter(entity -> entity instanceof AbstractCommandEntity)
                            .map(entity -> (AbstractCommandEntity) entity)
                            .collect(Collectors.toList())));

    // Switch assignment from listener -> Device -> Entity -> topic to topic -> Listener
    entityMap.entrySet().stream()
        .filter(entry -> !entry.getValue().isEmpty())
        .flatMap(
            entry ->
                // Filter entities by command topics
                entry.getValue().stream()
                    .map(configGenerator::getFullCommandTopic)
                    .map(
                        commandTopic ->
                            new AbstractMap.SimpleEntry<>(commandTopic, entry.getKey())))
        .forEach(
            entry -> {
              if (!topicsMap.containsKey(entry.getKey()))
                topicsMap.put(entry.getKey(), new LinkedList<>());

              topicsMap.get(entry.getKey()).add(entry.getValue());
            });

    return topicsMap;
  }
}
