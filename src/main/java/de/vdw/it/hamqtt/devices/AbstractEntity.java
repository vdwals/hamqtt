package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import de.vdw.it.hamqtt.services.TopicGenerator;
import java.util.Arrays;
import java.util.List;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.apache.commons.text.CaseUtils;

@SuperBuilder
@EqualsAndHashCode
@ToString
public abstract class AbstractEntity {
  private static final String RELATIVE_TOPIC = "~";
  
  @NonNull @Getter private String objectId;

  @Getter private Integer qos;
  
  @Getter private String uniqueId;
  
  @Getter private DeviceInformation device;
  
  @Getter private String icon;
  
  @Getter private String name;
  
  @Getter private String payloadAvailable;
  
  @Getter private String payloadNotAvailable;


  @JsonIgnore
  public abstract String getClassName();
  
  @JsonIgnore
  public String getJsonObjectId() {
    return getObjectId().replaceAll("([a-z])([A-Z]+)","$1_$2").toLowerCase();
  }

  public String getAvailabilityTopic() {
    return getRelativeTopic(TopicGenerator.STATUS);
  }

  protected String getRelativeTopic(String topic) {
    return TopicGenerator.buildTopic(List.of(RELATIVE_TOPIC, topic));
  }

  public String getStateTopic() {
    return getRelativeTopic(TopicGenerator.DATA_TOPIC);
  }
}
