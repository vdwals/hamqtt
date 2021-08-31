package de.vdw.it.hamqtt;

import de.vdw.it.hamqtt.devices.IUpdateListener;
import de.vdw.it.hamqtt.devices.Node;
import de.vdw.it.hamqtt.devices.binarySensor.BinarySensor;
import de.vdw.it.hamqtt.devices.binarySensor.DeviceClass;
import de.vdw.it.hamqtt.services.ConfigGenerator;
import de.vdw.it.hamqtt.services.TopicGenerator;
import de.vdw.it.hamqtt.services.ValueGenerator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
@Slf4j
public class Service implements MqttCallback, IUpdateListener {
  @NonNull Settings settings;

  private final TopicGenerator topicGenerator = new TopicGenerator();
  private final ValueGenerator valueGenerator = new ValueGenerator(this.topicGenerator);
  private final ConfigGenerator configGenerator = new ConfigGenerator(this.topicGenerator);

  MqttConnectOptions options;
  MqttClient mqtt;

  String configTopic;
  String configMessage;

  List<Node> nodes = new ArrayList<>();

  public void addNodes(Collection<Node> values) {
    this.nodes.addAll(values);
  }

  private void buildServerSensor() {
    Node serverSensor = Node.builder().nodeId("server").build();
    serverSensor.addSensor(
        BinarySensor.builder()
            .name(this.settings.getSensorName())
            .deviceClass(DeviceClass.connectivity)
            .objectId("connection")
            .name("java-mqtt-bridge")
            .build());

    Map<String, String> configs =
        this.configGenerator.getConfigs(
            serverSensor, this.settings.getDiscoveryTopic(), this.settings.getBaseTopic());
    this.configTopic = configs.keySet().stream().findFirst().get();
    this.configMessage = configs.get(this.configTopic);

    this.nodes.add(serverSensor);

    log.info(String.format("Sensor generated: %s", serverSensor));
  }

  public void connect() {
    buildServerSensor();

    this.options = new MqttConnectOptions();

    if (StringUtils.isNotBlank(this.settings.getMqttUsername())
        && this.settings.getMqttPassword().length > 0) {
      this.options.setUserName(this.settings.getMqttUsername());
      this.options.setPassword(this.settings.getMqttPassword());
      this.options.setWill(this.configTopic, this.configMessage.getBytes(), 0, false);
    }

    try {
      this.mqtt =
          new MqttClient(
              String.format(
                  "tcp://%s:%s", this.settings.getMqttHost(), this.settings.getMqttPort()),
              this.settings.getSensorName());
      this.mqtt.setCallback(this);

      this.mqtt.connect(this.options);

      publishConfigs();
      publishValues();
    } catch (MqttException e) {
      log.error(e.getMessage(), e);
    }
  }

  @Override
  public void connectionLost(Throwable cause) {
    // TODO Auto-generated method stub

  }

  @Override
  public void deliveryComplete(IMqttDeliveryToken token) {
    // TODO Auto-generated method stub

  }

  public void disconnect() {
    try {
      this.mqtt.disconnect();
    } catch (MqttException e) {
      log.error(e.getMessage(), e);
    }
  }

  @Override
  public void messageArrived(String topic, MqttMessage message) throws Exception {
    // TODO Auto-generated method stub

  }

  public int publishConfigs() {
    AtomicInteger counter = new AtomicInteger();
    this.nodes.forEach(
        node -> {
          this.configGenerator
              .getConfigs(node, this.settings.getDiscoveryTopic(), this.settings.getBaseTopic())
              .forEach(
                  (topic, configJson) -> {
                    publishMessageWhileNoError(topic, configJson, counter);
                  });
        });

    return counter.get();
  }

  public void publishMessageWhileNoError(String topic, String message, AtomicInteger counter) {
    if (counter.get() != -1) {
      try {
        this.mqtt.publish(topic, new MqttMessage(message.getBytes()));
        counter.incrementAndGet();
      } catch (MqttException e) {
        log.error(e.getMessage(), e);
        counter.set(-1);
      }
    }
  }

  public int publishValues() {
    AtomicInteger counter = new AtomicInteger();
    this.nodes.forEach(
        node -> {
          this.valueGenerator
              .getValues(node, this.settings.getBaseTopic())
              .forEach(
                  (topic, json) -> {
                    publishMessageWhileNoError(topic, json, counter);
                  });
        });
    return counter.get();
  }
}
