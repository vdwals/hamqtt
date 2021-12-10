package de.vdw.it.hamqtt.services;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import javax.inject.Singleton;
import java.util.List;

import static de.vdw.it.hamqtt.utils.TopicUtils.buildTopic;

@Singleton
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TopicGenerator {

  public static final String STATUS_TOPIC = "status";

  public static final String DATA_TOPIC = "data";

  static final String NODES_TOPIC = "nodes";

  String baseTopic;

  public String getFullDataTopic(String nodeId) {
    return buildTopic(List.of(getFullTopic(nodeId), DATA_TOPIC));
  }

  public String getFullAvailabilityTopic(String nodeId) {
    return buildTopic(List.of(getFullTopic(nodeId), STATUS_TOPIC));
  }

  public String getFullTopic(String nodeId) {
    return buildTopic(List.of(baseTopic, NODES_TOPIC, nodeId));
  }
}
