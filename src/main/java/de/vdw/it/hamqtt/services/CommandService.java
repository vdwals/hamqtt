package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.ICommandListener;
import de.vdw.it.hamqtt.devices.AbstractCommandEntity;
import de.vdw.it.hamqtt.devices.Device;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CommandService {
  ConfigGenerator configGenerator;

  List<ICommandListener> commandListeners = new LinkedList<>();

  Map<String, List<ICommandListener>> topicsMap = new HashMap<>();

  public void addCommandListener(ICommandListener commandListener) {
    commandListeners.add(commandListener);

    rebuildTopicMap();
  }

  public Set<String> getCommandTopicsFromDevice(Device device) {
    if (device == null) return Collections.emptySet();
    return device
        .getAvailabilityEntityStream()
        .filter(entity -> entity instanceof AbstractCommandEntity)
        .map(entity -> (AbstractCommandEntity) entity)
        .map(configGenerator::getFullCommandTopic)
        .collect(Collectors.toSet());
  }

  private void rebuildTopicMap() {
    topicsMap.clear();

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
  }

  public void commandReceived(String topic, byte[] payload) {
    CollectionUtils.emptyIfNull(topicsMap.get(topic))
        .forEach(
            listener -> {
              log.debug("Publish message to listener {}", listener);
              listener.received(topic, payload);
            });
  }
}
