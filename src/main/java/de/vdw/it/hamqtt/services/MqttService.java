package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.ICommandListener;
import de.vdw.it.hamqtt.HomeAssistantMQTTService;
import de.vdw.it.hamqtt.IMqttUpdateListener;
import de.vdw.it.hamqtt.Settings;
import de.vdw.it.hamqtt.availability.Availability;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.commands.MqttCommand;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.Payload;
import de.vdw.it.hamqtt.devices.entities.BinarySensor;
import eu.lestard.easydi.EasyDI;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.client.mqttv3.*;
import org.javalite.async.Async;
import org.javalite.async.CommandListener;
import org.javalite.async.QueueConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Log4j2
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MqttService implements HomeAssistantMQTTService, IMqttMessageListener {
  static final String CONFIG_QUEUE = "CONFIG_MESSAGE";
  static final String VALUE_QUEUE  = "VALUE_MESSAGES";

  Settings settings;

  TopicGenerator topicGenerator;
  ValueGenerator valueGenerator;
  ConfigGenerator configGenerator;
  CommandService commandService;

  List<IMqttUpdateListener> listener = new LinkedList<>();

  MqttConnectOptions options = new MqttConnectOptions();

  Async async;

  MqttClient mqtt;

  @NonFinal Availability serverAvailability;

  List<Device> devices = new LinkedList<>();

  public MqttService(Settings settings, EasyDI easyDI) throws IOException, MqttException {
    this.settings = settings;

    // Build async service
    String filePath = Files.createTempDirectory("async").toFile().getCanonicalPath();

    async =
        new Async(
            filePath,
            false,
            new QueueConfig(CONFIG_QUEUE, new CommandListener(), 2),
            new QueueConfig(VALUE_QUEUE, new CommandListener(), 2));
    async.start();

    // Build mqtt service
    this.mqtt =
        new MqttClient(
            String.format("tcp://%s:%s", this.settings.getMqttHost(), this.settings.getMqttPort()),
            this.settings.getSensorName());
    this.mqtt.setCallback(this);

    //
    if (easyDI == null) {
      easyDI = new EasyDI();
    }

    topicGenerator = new TopicGenerator(settings.getBaseTopic());
    easyDI.bindInstance(TopicGenerator.class, topicGenerator);

    configGenerator = new ConfigGenerator(topicGenerator, settings.getDiscoveryTopic());
    easyDI.bindInstance(ConfigGenerator.class, configGenerator);

    valueGenerator = easyDI.getInstance(ValueGenerator.class);
    commandService = easyDI.getInstance(CommandService.class);
  }

  public void addDevice(Device device) {
    this.devices.add(device);
    commandService
        .getCommandTopicsFromDevice(device)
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
    commandService.addCommandListener(commandListener);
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

    reconnect();

    publishConfigs();
    publishValues();

    listener.forEach(IMqttUpdateListener::connected);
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
    String availabilityTopic = this.topicGenerator.getFullAvailabilityTopic(nodeId);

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
    onlineSensor.setValue(Payload.ON);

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

    commandService.commandReceived(topic, message.getPayload());
  }

  public void publishConfigs() {
    log.debug("Publishing configs of {} devices.", devices.size());

    Map<String, Set<byte[]>> messages =
        this.devices.stream()
            .map(this.configGenerator::getConfigs)
            .map(Map::entrySet)
            .flatMap(Set::stream)
            .collect(
                Collectors.groupingBy(
                    Map.Entry::getKey,
                    Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));

    async.send(CONFIG_QUEUE, new MqttCommand(messages, mqtt, true));
  }

  public void publishValues() {
    publishValues(false);
  }

  public void publishValues(boolean retain) {
    log.debug("Publishing values of {} devices.", devices.size());

    Map<String, Set<byte[]>> messages =
        this.devices.stream()
            .map(this.valueGenerator::getValues)
            .map(Map::entrySet)
            .flatMap(Set::stream)
            .collect(
                Collectors.groupingBy(
                    Map.Entry::getKey,
                    Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));

    async.send(VALUE_QUEUE, new MqttCommand(messages, mqtt, retain));
  }
}
