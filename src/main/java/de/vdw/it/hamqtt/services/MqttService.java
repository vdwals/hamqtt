package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.ICommandListener;
import de.vdw.it.hamqtt.HomeAssistantMQTTService;
import de.vdw.it.hamqtt.IMqttUpdateListener;
import de.vdw.it.hamqtt.Settings;
import de.vdw.it.hamqtt.availability.Availability;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.devices.binarySensor.BinarySensor;
import de.vdw.it.hamqtt.devices.switches.Switch;
import de.vdw.it.hamqtt.utils.TopicUtils;
import eu.lestard.easydi.EasyDI;
import lombok.AccessLevel;
import lombok.Synchronized;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.client.mqttv3.*;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@FieldDefaults(level = AccessLevel.PRIVATE)
@Slf4j
public class MqttService implements HomeAssistantMQTTService, IMqttMessageListener {
  final Settings settings;

  final TopicGenerator topicGenerator;
  final ValueGenerator valueGenerator;
  final ConfigGenerator configGenerator;
  final CommandService commandService;

  final List<IMqttUpdateListener> listener = new LinkedList<>();

  final MqttConnectOptions options = new MqttConnectOptions();

  MqttClient mqtt;

  Availability serverAvailability;

  final List<Device> devices = new LinkedList<>();

  public MqttService(Settings settings) {
    this.settings = settings;

    EasyDI easyDI = new EasyDI();

    topicGenerator = new TopicGenerator(settings.getBaseTopic());
    easyDI.bindInstance(TopicGenerator.class, topicGenerator);

    configGenerator = new ConfigGenerator(topicGenerator, settings.getDiscoveryTopic());
    easyDI.bindInstance(ConfigGenerator.class, configGenerator);

    valueGenerator = easyDI.getInstance(ValueGenerator.class);
  }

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
                log.info("Subscribing to topic {} for device {}", commandTopic, device);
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

  public void connect() {
    buildServerSensor();

    if (StringUtils.isNotBlank(this.settings.getMqttUsername())
        && this.settings.getMqttPassword().length > 0) {
      options.setUserName(this.settings.getMqttUsername());
      options.setPassword(this.settings.getMqttPassword());
      options.setWill(
          this.serverAvailability.getTopic(), AvailabilityEnum.OFFLINE.toBytes(), 0, true);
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
      log.debug("Connecting");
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

  private void buildServerSensor() {
    String nodeId = "ha-mqtt-server";
    String availabilityTopic =
        this.topicGenerator.getFullAvailabilityTopic(
            this.settings.getBaseTopic(), EntityClass.BINARY_SENSOR.toString(), nodeId);

    serverAvailability = Availability.builder().topic(availabilityTopic).build();

    Device serverDevice =
        Device.builder()
            .name("HA-MQTT-Server")
            .swVersion("3.1.0")
            .nodeId(nodeId)
            .defaultAvailability(serverAvailability)
            .build();

    BinarySensor onlineSensor =
        BinarySensor.builder()
            .name(this.settings.getSensorName())
            .deviceClass(BinarySensor.DeviceClass.connectivity)
            .objectId("ha-mqtt-server_" + this.settings.getSensorName())
            .build();

    serverDevice.addEntity(onlineSensor);

    this.devices.add(serverDevice);
    onlineSensor.setValue(BinarySensor.Payload.ON.toString());

    log.info(String.format("Sensor generated: %s", serverDevice));
  }

  @Override
  public void connectionLost(Throwable cause) {
    log.info("Connection lost", cause);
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
      log.info("Disconnected");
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
                    .map(
                        sSwitch -> {
                          String fullTopic =
                              this.configGenerator.getFullTopic(
                                  this.settings.getBaseTopic(), sSwitch);
                          String commandTopic = sSwitch.getCommandTopic();
                          commandTopic =
                              StringUtils.remove(
                                  commandTopic,
                                  AbstractEntity.RELATIVE_TOPIC + TopicGenerator.DELIMITER);

                          return TopicGenerator.buildTopic(fullTopic, commandTopic);
                        })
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
    log.debug("Publishing configs of {} devices.", devices.size());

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
    log.debug("Publishing {} messages to {} topics.", messages.values().size(), messages.size());

    AtomicInteger counter = new AtomicInteger();

    messages.forEach(
        (topic, messageSet) ->
            messageSet.forEach(
                message -> {
                  String messageString = new String(message, StandardCharsets.UTF_8);
                  if (messageString.length() > 255) {
                    log.warn("Message exceeds limit of 255 characters {}", messageString);
                  }

                  try {

                    log.debug("Publishing message {}", counter.get());
                    this.mqtt.publish(topic, message, 0, retain);
                    log.debug("Message published: {}", counter.getAndIncrement());

                  } catch (MqttException e) {
                    log.error(e.getMessage(), e);
                  }
                }));
  }

  public void publishValues() {
    publishValues(false);
  }

  public void publishValues(boolean retain) {
    log.debug("Publishing values of {} devices.", devices.size());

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
