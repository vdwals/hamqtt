package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import de.vdw.it.hamqtt.availability.Availability;
import de.vdw.it.hamqtt.services.TopicGenerator;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.util.List;

@SuperBuilder
@EqualsAndHashCode
@ToString
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public abstract class AbstractEntity {
  static final String RELATIVE_TOPIC = "~";

  @NonNull String objectId;

  Integer qos;

  String uniqueId;

  @ToString.Exclude @Setter Device device;

  String icon;

  String name;

  String payloadAvailable;

  String payloadNotAvailable;

  EntityCategory entityCategory;
  
  Availability availability;

  @JsonIgnore @Setter Object value;

  @SuppressWarnings("unused")
  public enum EntityCategory {
    /**
     * Set to config for an entity which allows changing the configuration of a device, for example
     * a switch entity making it possible to turn the background illumination of a switch on and
     * off.
     */
    config,

    /**
     * Set to diagnostic for an entity exposing some configuration parameter or diagnostics of a
     * device but does not allow changing it, for example a sensor showing RSSI or MAC-address.
     */
    diagnostic,

    /**
     * Set to system for an entity which is not useful for the user to interact with. As an example
     * the auto generated energy cost sensors are not useful on their own because they reset from 0
     * every time home assistant is restarted or the energy settings are changed and thus have their
     * entity category set to system.
     */
    system
  }

  @JsonIgnore
  public abstract EntityClass getClassName();

  @SuppressWarnings("unused")
  public String getAvailabilityTopic() {
    return getRelativeTopic(TopicGenerator.STATUS);
  }

  protected String getRelativeTopic(String topic) {
    return TopicGenerator.buildTopic(List.of(RELATIVE_TOPIC, topic));
  }

  @SuppressWarnings("unused")
  public String getStateTopic() {
    return getRelativeTopic(TopicGenerator.DATA_TOPIC);
  }
}
