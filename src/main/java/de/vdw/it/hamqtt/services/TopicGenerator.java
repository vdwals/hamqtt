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

  public String getFullDataTopic(String className, String nodeId) {
    return buildTopic(List.of(getFullTopic(className, nodeId), DATA_TOPIC));
  }

  public String getFullAvailabilityTopic(String className, String nodeId) {
    return buildTopic(List.of(getFullTopic(className, nodeId), STATUS_TOPIC));
  }

  public String getFullTopic(String className, String nodeId) {
    return buildTopic(List.of(baseTopic, NODES_TOPIC, className, nodeId));
  }
}
