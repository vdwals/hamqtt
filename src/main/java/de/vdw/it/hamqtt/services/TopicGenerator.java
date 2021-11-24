package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.Device;
import org.apache.commons.lang3.ObjectUtils;
import org.javalite.common.Util;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class TopicGenerator {
  public static final String STATUS = "status";

  private static final String NODES_TOPIC = "nodes";

  public static final String DATA_TOPIC = "data";

  public static final String COMMAND_TOPIC = "set";

  public static final String DELIMITER = "/";

  public static String buildTopic(String... topics) {
    return buildTopic(Arrays.asList(topics));
  }

  public static String buildTopic(List<Object> topics) {
    List<Object> filteredList =
        topics.stream().filter(ObjectUtils::anyNotNull).collect(Collectors.toList());
    return Util.join(filteredList, DELIMITER);
  }

  public String getFullDataTopic(String valueTopic, String className, String nodeId) {
    return buildTopic(List.of(getFullTopic(valueTopic, className, nodeId), DATA_TOPIC));
  }

  public String getFullStateTopic(String valueTopic, String className, String nodeId) {
    return buildTopic(List.of(getFullTopic(valueTopic, className, nodeId), STATUS));
  }

  public String getFullTopic(String valueTopic, String className, String nodeId) {
    return buildTopic(List.of(valueTopic, NODES_TOPIC, className, nodeId));
  }

  public String getIdPath(Device device, AbstractEntity entity) {
    if (entity.getUniqueId() != null) {
      return entity.getObjectId();
    } else {
      return TopicGenerator.buildTopic(device.getNodeId(), entity.getObjectId());
    }
  }
}
