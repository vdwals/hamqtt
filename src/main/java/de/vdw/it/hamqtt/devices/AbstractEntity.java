package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import de.vdw.it.hamqtt.services.TopicGenerator;
import java.util.Arrays;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@EqualsAndHashCode
@ToString
public abstract class AbstractEntity {
  private static final String RELATIVE_TOPIC = "~";
  
  @NonNull @Getter String objectId;

  Integer qos;

  String uniqueId;

  DeviceInformation device;

  String icon;

  String name;

  String payloadAvailable;

  String payloadNotAvailable;


  @JsonIgnore
  public abstract String getClassName();

  public String getAvailabilityTopic() {
    return getRelativeTopic(TopicGenerator.STATUS);
  }

  protected String getRelativeTopic(String topic) {
    return TopicGenerator.buildTopic(Arrays.asList(RELATIVE_TOPIC, topic));
  }

  public String getStateTopic() {
    return getRelativeTopic(TopicGenerator.DATA_TOPIC);
  }
}
