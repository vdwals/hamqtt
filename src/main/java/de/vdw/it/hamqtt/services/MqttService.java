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
import java.util.stream.Stream;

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

  @SuppressWarnings("unused")
  public void addListener(IMqttUpdateListener mqttUpdateListener) {
    this.listener.add(mqttUpdateListener);
  }

  public void connect() {

    if (StringUtils.isNotBlank(this.settings.getMqttUsername())
        && this.settings.getMqttPassword().length > 0) {
      options.setUserName(this.settings.getMqttUsername());
      options.setPassword(this.settings.getMqttPassword());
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

  public int publishConfigs() {
    AtomicInteger counter = new AtomicInteger();
    this.devices.forEach(
        device ->
            this.configGenerator
                .getConfigs(device, this.settings.getDiscoveryTopic(), this.settings.getBaseTopic())
                .forEach(
                    (topic, configJson) ->
                        publishMessageWhileNoError(
                            topic, configJson.getBytes(StandardCharsets.UTF_8), counter, true)));

    return counter.get();
  }

  private void publishMessageWhileNoError(
      String topic, byte[] message, AtomicInteger counter, boolean retain) {
    if (counter.get() != -1) {
      try {
        String messageString = new String(message, StandardCharsets.UTF_8);
        if (messageString.length() > 255) {
          log.warn("Message exceeds limit of 255 characters {}", messageString);
        }
        this.mqtt.publish(topic, message, 0, retain);
        counter.incrementAndGet();
      } catch (MqttException e) {
        log.error(e.getMessage(), e);
        counter.set(-1);
        reconnect();
      }
    }
  }

  public int publishValues() {
    AtomicInteger counter = new AtomicInteger();
    this.devices.forEach(
        device ->
            this.valueGenerator
                .getValues(device, this.settings.getBaseTopic())
                .forEach((topic, json) -> publishMessageWhileNoError(topic, json, counter, false)));
    return counter.get();
  }

  @SuppressWarnings("unused")
  public int publishValues(boolean retain) {
    AtomicInteger counter = new AtomicInteger();
    this.devices.forEach(
        device ->
            this.valueGenerator
                .getValues(device, this.settings.getBaseTopic())
                .forEach(
                    (topic, json) -> publishMessageWhileNoError(topic, json, counter, retain)));
    return counter.get();
  }
}
