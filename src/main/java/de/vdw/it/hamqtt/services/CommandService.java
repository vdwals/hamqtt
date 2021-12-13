package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.ICommandListener;
import de.vdw.it.hamqtt.commands.ClientCommand;
import de.vdw.it.hamqtt.devices.AbstractCommandEntity;
import de.vdw.it.hamqtt.devices.Device;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.collections4.CollectionUtils;
import org.javalite.async.Async;
import org.javalite.async.CommandListener;
import org.javalite.async.QueueConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;

@Log4j2
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CommandService {
  static String COMMAND_QUEUE = "COMMAND_QUEUE";

  Async async;
  ConfigGenerator configGenerator;

  List<ICommandListener> commandListeners = new LinkedList<>();

  Map<String, List<ICommandListener>> topicsMap = new HashMap<>();

  public CommandService(ConfigGenerator configGenerator) throws IOException {
    this.configGenerator = configGenerator;

    // Build async service
    String filePath = Files.createTempDirectory("cl").toFile().getCanonicalPath();

    async = new Async(filePath, false, new QueueConfig(COMMAND_QUEUE, new CommandListener(), 0));
    async.start();
  }

  public void addCommandListener(ICommandListener commandListener) {
    commandListeners.add(commandListener);

    rebuildTopicMap();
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
    rebuildTopicMap();

    async.send(COMMAND_QUEUE, new ClientCommand(topicsMap, topic, payload));
  }
}
