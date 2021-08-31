package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import de.vdw.it.hamqtt.services.TopicGenerator;
import java.util.Arrays;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

@SuperBuilder
@EqualsAndHashCode
@ToString
public abstract class AbstractSensor {
  private static final String RELATIVE_TOPIC = "~";

  @NonNull @Getter String objectId;

  Device device;

  Boolean enabledByDefault;

  Integer expireAfter;

  Boolean forceUpdate;

  String icon;

  String name;

  String payloadAvailable;

  String payloadNotAvailable;

  Integer qos;

  String uniqueId;

  String valueTemplate;

  public String getAvailabilityTopic() {
    return getRelativeTopic(TopicGenerator.STATUS);
  }

  @JsonIgnore
  public abstract String getClassName();

  protected String getRelativeTopic(String topic) {
    return TopicGenerator.buildTopic(Arrays.asList(RELATIVE_TOPIC, topic));
  }

  public String getStateTopic() {
    return getRelativeTopic(TopicGenerator.DATA_TOPIC);
  }

  public String getValueTemplate() {
    return ObjectUtils.getIfNull(
        this.valueTemplate, () -> String.format("{{ value_json.%s }}", this.objectId));
  }
}
