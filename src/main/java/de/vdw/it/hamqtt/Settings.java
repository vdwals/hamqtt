package de.vdw.it.hamqtt;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;
import org.apache.commons.lang3.ObjectUtils;

@Builder
@Value
public class Settings {

  @Builder.Default @NonNull String discoveryTopic = "homeassistant";

  @NonNull String sensorName;

  String baseTopic;

  @NonNull String mqttHost;

  @Builder.Default @NonNull String mqttPort = "1883";

  @NonNull String mqttUsername;

  @Builder.Default @NonNull char[] mqttPassword = new char[0];

  public String getBaseTopic() {
    return ObjectUtils.firstNonNull(this.baseTopic, this.sensorName, this.discoveryTopic);
  }
}
