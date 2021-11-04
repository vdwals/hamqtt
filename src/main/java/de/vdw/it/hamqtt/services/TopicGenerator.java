package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.devices.AbstractEntity;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.lang3.ObjectUtils;
import org.javalite.common.Util;

public class TopicGenerator {
  public static final String STATUS = "status";

  private static final String NODES_TOPIC = "nodes";

  public static final String DATA_TOPIC = "data";

  public static final String COMMAND_TOPIC = "set";

  public static final String DELIMITER = "/";

  public static String buildTopic(List<Object> topics) {
    List<Object> filteredList =
        topics.stream().filter(ObjectUtils::anyNotNull).collect(Collectors.toList());
    return Util.join(filteredList, DELIMITER);
  }

  public String getFullDataTopic(String valueTopic, AbstractEntity device, String nodeId) {
    return buildTopic(Arrays.asList(getFullTopic(valueTopic, device, nodeId), DATA_TOPIC));
  }

  public String getFullStateTopic(String valueTopic, AbstractEntity device, String nodeId) {
    return buildTopic(Arrays.asList(getFullTopic(valueTopic, device, nodeId), STATUS));
  }

  public String getFullTopic(String valueTopic, AbstractEntity device, String nodeId) {
    return buildTopic(Arrays.asList(valueTopic, NODES_TOPIC, device.getClassName(), nodeId));
  }
}
