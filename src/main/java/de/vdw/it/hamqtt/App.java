package de.vdw.it.hamqtt;

import de.vdw.it.hamqtt.Settings.SettingsBuilder;
import de.vdw.it.hamqtt.devices.AbstractItem;
import de.vdw.it.hamqtt.devices.Node;
import de.vdw.it.hamqtt.devices.binarySensor.BinarySensor;
import de.vdw.it.hamqtt.utils.JsonUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import org.apache.commons.lang3.StringUtils;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

public class App implements Callable<Integer> {

  private static class Sensor {
    @Option(
        names = {"-no", "--nodeid"},
        description = "Node id of sensor",
        required = true)
    String nodeId;

    @Option(
        names = {"-id", "--objectid"},
        description = "Object id of sensor",
        required = true)
    String objectId;

    @Option(
        names = {"-t", "--type"},
        description = "Type of sensor: Binary_Sensor, Sensor",
        required = true)
    String type;

    @Parameters(
        description = "Further attributes. E.g.: \"unit_of_measurement=C,icon=hass:temp\"",
        split = ",",
        arity = "0..*")
    Map<String, String> sensorAttributes;

    private Map<String, String> getAttributes() {
      HashMap<String, String> resultMap = new HashMap<>(this.sensorAttributes);
      resultMap.put("object_id", this.objectId);
      return resultMap;
    }
  }

  @Option(
      names = {"-d", "--discoverytopic"},
      description = "sets the discovery topic of homeassistant. Default: 'homeassistant'")
  String discoveryTopic;

  @Option(
      names = {"-n", "--name"},
      description = "Name of the sensor node")
  String sensorName;

  @Option(
      names = {"-b", "--basetopic"},
      description =
          "Sets the base topic to publish sensor values. Default is sensor node name or discovery topic")
  String baseTopic;

  @Option(
      names = {"-h", "--host"},
      description = "MQTT Host",
      required = true)
  String mqttHost;

  @Option(
      names = {"-p", "--port"},
      description = "MQTT Port. Default: 1883")
  String mqttPort;

  @Option(
      names = {"-u", "--username"},
      description = "Username for MQTT-Server")
  String mqttUsername;

  @Option(
      names = {"-pw", "--password"},
      description = "Password for MQTT-Server")
  String mqttPassword;

  @Option(
      names = {"-o", "--oneshot"},
      description = "Set if connection should be closed after sensor value publishing.")
  boolean oneShot;

  @ArgGroup(multiplicity = "1..*", exclusive = false)
  List<Sensor> sensors;

  @Option(
      names = {"-v", "--values"},
      description =
          "Map of sensor values as key=value pairs, separated by '|' with object_id as key. E.g.: \"online=true|temperature=28.7\"",
      required = true)
  Map<String, String> values;

  @Override
  public Integer call() {
    SettingsBuilder settingsBuilder = Settings.builder().mqttHost(this.mqttHost);
    if (StringUtils.isNotBlank(this.baseTopic)) {
      settingsBuilder.baseTopic(this.baseTopic);
    }
    if (StringUtils.isNotBlank(this.discoveryTopic)) {
      settingsBuilder.discoveryTopic(this.discoveryTopic);
    }
    if (StringUtils.isNotBlank(this.sensorName)) {
      settingsBuilder.sensorName(this.sensorName);
    }
    if (StringUtils.isNotBlank(this.mqttPort)) {
      settingsBuilder.mqttPort(this.mqttPort);
    }
    if (StringUtils.isNotBlank(this.mqttUsername)) {
      settingsBuilder.mqttUsername(this.mqttUsername);
    }
    if (this.mqttPassword != null) {
      settingsBuilder.mqttPassword(this.mqttPassword.toCharArray());
    }

    Service s = new Service(settingsBuilder.build());

    s.connect();

    Map<String, Node> nodeNodeIdMap = new HashMap<>();
    Map<String, Node> nodeObjectIdMap = new HashMap<>();

    this.sensors.forEach(sensor -> {
      AbstractItem sensorDto = null;
      switch (sensor.type) {
        case "Binary_Sensor":
          sensorDto = JsonUtils.jsonMapper.convertValue(sensor.getAttributes(), BinarySensor.class);
          break;
        case "Sensor":
          sensorDto = JsonUtils.jsonMapper.convertValue(sensor.getAttributes(),
              de.vdw.it.hamqtt.devices.sensor.Sensor.class);
          break;
        case "Switch":
          sensorDto = JsonUtils.jsonMapper.convertValue(sensor.getAttributes(),
              de.vdw.it.hamqtt.devices.switches.Switch.class);
          break;
        default:
          break;
      }

      if (sensorDto != null) {
        if (!nodeNodeIdMap.containsKey(sensor.nodeId)) {
          Node node = new Node(sensor.nodeId);
          nodeNodeIdMap.put(sensor.nodeId, node);
        }
        nodeObjectIdMap.put(sensor.objectId, nodeNodeIdMap.get(sensor.nodeId));
        nodeNodeIdMap.get(sensor.nodeId).addItem(sensorDto);
      }
    });

    s.addNodes(nodeNodeIdMap.values());

    int configsPublished = s.publishConfigs();

    if (configsPublished == -1) {
      s.disconnect();
      return -1;
    }

    this.values.forEach(
        (objectId, value) -> {
          Node node = nodeObjectIdMap.get(objectId);
          node.updateValue(objectId, value);
        });

    int valuesPublished = s.publishValues();
    s.disconnect();

    if (valuesPublished == -1) {
      return -1;
    }

    return configsPublished * 1000 + valuesPublished;
  }
}
