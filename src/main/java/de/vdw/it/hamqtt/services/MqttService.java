package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.HomeAssistantMQTTService;
import de.vdw.it.hamqtt.IMqttUpdateListener;
import de.vdw.it.hamqtt.Settings;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.binarySensor.BinarySensor;
import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Synchronized;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.client.mqttv3.*;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
@Slf4j
public class MqttService implements HomeAssistantMQTTService {
  public static final String OBJECT_ID = "connection";
  @NonNull Settings settings;

  final TopicGenerator topicGenerator = new TopicGenerator();
  final ValueGenerator valueGenerator = new ValueGenerator(this.topicGenerator);
  final ConfigGenerator configGenerator = new ConfigGenerator(this.topicGenerator);

  final List<IMqttUpdateListener> listener = new ArrayList<>();

  MqttClient mqtt;

  String configTopic;
  byte[] configMessage;

  final List<Device> devices = new LinkedList<>();

  public void addDevice(Device device) {
    this.devices.add(device);
  }

  public void addDevices(Collection<Device> devices) {
    this.devices.addAll(devices);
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

    log.debug(String.format("Sensor generated: %s", serverSensor));
  }

  public void connect() {
    buildServerSensor();

    MqttConnectOptions options = new MqttConnectOptions();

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

      log.debug("Connecting");
      this.mqtt.connect(options);

      publishConfigs();
      publishValues();

      listener.forEach(IMqttUpdateListener::connected);
    } catch (MqttException e) {
      log.error(e.getMessage(), e);
    }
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
    listener.forEach(listener -> listener.received(topic, message));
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
        (topic, messageSet) -> {
          messageSet.forEach(
              message -> {
                String messageString = new String(message, StandardCharsets.UTF_8);
                if (messageString.length() > 255) {
                  log.warn("Message exceeds limit of 255 characters {}", message);
                }

                try {

                  log.debug("Publishing message {}", counter.get());
                  this.mqtt.publish(topic, message, 0, retain);
                  log.debug("Message published: {}", counter.getAndIncrement());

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
