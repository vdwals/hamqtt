package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.ICommandListener;
import de.vdw.it.hamqtt.HomeAssistantMQTTService;
import de.vdw.it.hamqtt.IMqttUpdateListener;
import de.vdw.it.hamqtt.Settings;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.devices.binarySensor.BinarySensor;
import de.vdw.it.hamqtt.devices.switches.Switch;
import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Synchronized;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.client.mqttv3.*;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
@Slf4j
public class MqttService implements HomeAssistantMQTTService, IMqttMessageListener {
  @NonNull Settings settings;

  final TopicGenerator topicGenerator = new TopicGenerator();
  final ValueGenerator valueGenerator = new ValueGenerator(this.topicGenerator);
  final ConfigGenerator configGenerator = new ConfigGenerator(this.topicGenerator);

  final List<IMqttUpdateListener> listener = new LinkedList<>();

  final List<ICommandListener> commandListeners = new LinkedList<>();

  final MqttConnectOptions options = new MqttConnectOptions();

  MqttClient mqtt;

  String configTopic;
  byte[] configMessage;

  final List<Device> devices = new LinkedList<>();

  @SuppressWarnings("unused")
  public void addDevice(Device device) {
    this.devices.add(device);
    device.getEntities().stream()
        .filter(entity -> entity.getClassName() == EntityClass.SWITCH)
        .map(entity -> (Switch) entity)
        .map(
            switchEntity ->
                TopicGenerator.buildTopic(
                    List.of(
                        topicGenerator.getFullTopic(
                            settings.getBaseTopic(),
                            switchEntity.getClassName().toString(),
                            device.getNodeId()),
                        switchEntity.getObjectId(),
                        TopicGenerator.COMMAND_TOPIC)))
        .forEach(
            commandTopic -> {
              try {
                log.info("Subscribung to topic {} for device {}", commandTopic, device);
                mqtt.subscribe(commandTopic, this);
              } catch (MqttException e) {
                log.error("Could not subscribe to topic: " + commandTopic, e);
              }
            });
  }

  public void addCommandListener(ICommandListener commandListener) {
    commandListeners.add(commandListener);
  }

  public void addListener(IMqttUpdateListener mqttUpdateListener) {
    this.listener.add(mqttUpdateListener);
  }

  private void buildServerSensor() {
    Device serverSensor =
        Device.builder().name("HA-MQTT-Server").swVersion("3.0.0").nodeId("ha-mqtt-server").build();
    BinarySensor onlineSensor =
        BinarySensor.builder()
            .name(this.settings.getSensorName())
            .deviceClass(BinarySensor.DeviceClass.connectivity)
            .objectId("ha-mqtt-server_" + OBJECT_ID)
            .build();
    serverSensor.addEntity(onlineSensor);

    Map<String, byte[]> configs =
        this.configGenerator.getConfigs(
            serverSensor, this.settings.getDiscoveryTopic(), this.settings.getBaseTopic());
    this.configTopic = configs.keySet().stream().findFirst().get();
    this.configMessage = configs.get(this.configTopic);

    this.devices.add(serverSensor);
    onlineSensor.setValue(AvailabilityEnum.ONLINE);

    log.info(String.format("Sensor generated: %s", serverSensor));
  }

  public void connect() {

    if (StringUtils.isNotBlank(this.settings.getMqttUsername())
        && this.settings.getMqttPassword().length > 0) {
      options.setUserName(this.settings.getMqttUsername());
      options.setPassword(this.settings.getMqttPassword());
      options.setWill(this.configTopic, this.configMessage, 0, true);
    }

    try {
      this.mqtt =
          new MqttClient(
              String.format(
                  "tcp://%s:%s", this.settings.getMqttHost(), this.settings.getMqttPort()),
              this.settings.getSensorName());
      this.mqtt.setCallback(this);

      reconnect();

      publishConfigs();
      publishValues();

      listener.forEach(IMqttUpdateListener::connected);
    } catch (MqttException e) {
      log.error(e.getMessage(), e);
    }
  }

  private void reconnect() {
    try {
      this.mqtt.connect(options);
    } catch (MqttException e) {
      log.error("Reconnection failed:", e);
      new Timer()
          .schedule(
              new TimerTask() {
                @Override
                public void run() {
                  reconnect();
                }
              },
              TimeUnit.SECONDS.toMillis(30));
    }
  }
  
  // TODO Introduce complete unavailable topic by setting last will and testament and overwrite availability topic in all configs.
  private void buildServerSensor() {
    Device serverSensor =
            Device.builder().name("HA-MQTT-Server").swVersion("3.0.0").nodeId("ha-mqtt-server").build();
    BinarySensor onlineSensor =
            BinarySensor.builder()
                        .name(this.settings.getSensorName())
                        .deviceClass(BinarySensor.DeviceClass.connectivity)
                        .objectId("ha-mqtt-server_" + OBJECT_ID)
                        .build();
    serverSensor.addEntity(onlineSensor);
    
    Map<String, String> configs =
            this.configGenerator.getConfigs(
                    serverSensor, this.settings.getDiscoveryTopic(), this.settings.getBaseTopic());
        
    this.devices.add(serverSensor);
    onlineSensor.setValue(AvailabilityEnum.ONLINE);
    
    log.info(String.format("Sensor generated: %s", serverSensor));
  }

  @Override
  public void connectionLost(Throwable cause) {
    listener.forEach(IMqttUpdateListener::connectionLost);
  }

  @Override
  public void deliveryComplete(IMqttDeliveryToken token) {
    // TODO Auto-generated method stub

  }

  public void disconnect() {
    try {
      this.mqtt.disconnect();
      listener.forEach(IMqttUpdateListener::disconnected);
    } catch (MqttException e) {
      log.error(e.getMessage(), e);
    }
  }

  @Override
  public void messageArrived(String topic, MqttMessage message) {
    byte[] payload = message.getPayload();
    log.debug("MQTT Message received: {} = {}", topic, new String(payload));
    listener.forEach(listener -> listener.received(topic, message));

    // Reduce device to entities
    Map<ICommandListener, List<AbstractEntity>> entityMap =
        commandListeners.stream()
            .collect(
                Collectors.toMap(
                    cl -> cl,
                    cl ->
                        cl.getDevices().stream()
                            .flatMap(device -> device.getEntities().stream())
                            .filter(entity -> entity.getClassName() == EntityClass.SWITCH)
                            .collect(Collectors.toList())));

    // Switch assignment from listener -> Device -> Entity -> topic to topic -> Listener
    Map<String, List<ICommandListener>> topicsMap = new HashMap<>();
    entityMap.entrySet().stream()
        .filter(entry -> !entry.getValue().isEmpty())
        .flatMap(
            entry ->
                // Filter entities by command topics
                entry.getValue().stream()
                    .map(entity -> (Switch) entity)
                    .map(Switch::getCommandTopic)
                    .map(
                        commandTopic ->
                            new AbstractMap.SimpleEntry<>(commandTopic, entry.getKey())))
        .forEach(
            entry -> {
              if (!topicsMap.containsKey(entry.getKey()))
                topicsMap.put(entry.getKey(), new LinkedList<>());

              topicsMap.get(entry.getKey()).add(entry.getValue());
            });

    CollectionUtils.emptyIfNull(topicsMap.get(topic))
        .forEach(
            listener -> {
              log.debug("Publish message to listener {}", listener);
              listener.received(topic, payload);
            });
  }

  public void publishConfigs() {
    Map<String, Set<byte[]>> messages =
        this.devices.stream()
            .map(
                device ->
                    this.configGenerator.getConfigs(
                        device, this.settings.getDiscoveryTopic(), this.settings.getBaseTopic()))
            .map(Map::entrySet)
            .flatMap(Set::stream)
            .collect(
                Collectors.groupingBy(
                    Map.Entry::getKey,
                    Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));

    publishMessageWhileNoError(messages, true);
  }

  @Synchronized
  private void publishMessageWhileNoError(Map<String, Set<byte[]>> messages, boolean retain) {
    messages.forEach(
        (topic, messageSet) -> {
          messageSet.forEach(
              message -> {
                String messageString = new String(message, StandardCharsets.UTF_8);
                if (messageString.length() > 255) {
                  log.warn("Message exceeds limit of 255 characters {}", message);
                }

                try {
                  this.mqtt.publish(topic, message, 0, retain);
                } catch (MqttException e) {
                  log.error(e.getMessage(), e);
                }
              });
        });
  }

  public void publishValues() {
    publishValues(false);
  }

  public void publishValues(boolean retain) {
    Map<String, Set<byte[]>> messages =
        this.devices.stream()
            .map(device -> this.valueGenerator.getValues(device, this.settings.getBaseTopic()))
            .map(Map::entrySet)
            .flatMap(Set::stream)
            .collect(
                Collectors.groupingBy(
                    Map.Entry::getKey,
                    Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));

    publishMessageWhileNoError(messages, retain);
  }
}
