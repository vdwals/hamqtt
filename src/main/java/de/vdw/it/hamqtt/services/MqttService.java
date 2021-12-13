package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.IMqttUpdateListener;
import de.vdw.it.hamqtt.Settings;
import de.vdw.it.hamqtt.availability.Availability;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.devices.Device;
import lombok.AccessLevel;
import lombok.Setter;
import lombok.Value;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.client.mqttv3.*;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Value
public class MqttService implements IMqttMessageListener, MqttCallback {
  Settings settings;

  ValueGenerator valueGenerator;
  ConfigGenerator configGenerator;
  CommandService commandService;

  Set<IMqttUpdateListener> listener = new HashSet<>();

  MqttConnectOptions options = new MqttConnectOptions();

  MqttClient mqtt;

  @NonFinal @Setter Availability serverAvailability;

  public MqttService(
      Settings settings,
      ValueGenerator valueGenerator,
      ConfigGenerator configGenerator,
      CommandService commandService)
      throws MqttException {
    this.settings = settings;
    this.valueGenerator = valueGenerator;
    this.configGenerator = configGenerator;
    this.commandService = commandService;

    // Build mqtt service
    this.mqtt =
        new MqttClient(
            String.format("tcp://%s:%s", this.settings.getMqttHost(), this.settings.getMqttPort()),
            this.settings.getSensorName());
    this.mqtt.setCallback(this);
  }

  public void addListener(IMqttUpdateListener mqttUpdateListener) {
    this.listener.add(mqttUpdateListener);
  }

  public void connect() {
    if (StringUtils.isNotBlank(this.settings.getMqttUsername())
        && this.settings.getMqttPassword().length > 0) {
      options.setUserName(this.settings.getMqttUsername());
      options.setPassword(this.settings.getMqttPassword());
      if (serverAvailability != null) {
        options.setWill(
            this.serverAvailability.getTopic(), AvailabilityEnum.OFFLINE.toBytes(), 0, true);
      }
    }

    reconnect();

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

  public void publishConfigs(Collection<Device> devices) {
    Map<String, Set<byte[]>> configMessages = configGenerator.getConfigMessages(devices);

    publish(configMessages, true);
  }

  public void publish(Map<String, Set<byte[]>> messages, boolean retain) {
    if (!mqtt.isConnected()) {
      reconnect();
    }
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

                    log.trace("Publishing message {}", counter.get());
                    this.mqtt.publish(topic, message, 0, retain);
                    log.trace("Message published: {}", counter.getAndIncrement());

                  } catch (MqttException e) {
                    log.error(e.getMessage(), e);
                  }
                }));
  }

  public void publishValues(Collection<Device> devices) {
    Map<String, Set<byte[]>> messages = this.valueGenerator.getValueMessages(devices);

    publish(messages, false);
  }

  public void subscribe(String commandTopic) {
    try {
      mqtt.subscribe(commandTopic, this);
    } catch (MqttException e) {
      log.error(e.getMessage(), e);
    }
  }
}
