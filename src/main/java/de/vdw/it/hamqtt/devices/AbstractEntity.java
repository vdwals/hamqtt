package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Objects;

@SuperBuilder
@EqualsAndHashCode
@ToString
@Getter
@Setter
public abstract class AbstractEntity {
  /**
   * The maximum QoS level of the state topic. Default is 0 and will also be used to publishing
   * messages.
   */
  private final Integer qos;

  /**
   * Information about the device this Number is a part of to tie it into the device registry. Only
   * works through MQTT discovery and when unique_id is set. At least one of identifiers or
   * connections must be present to identify the device.
   */
  @ToString.Exclude @EqualsAndHashCode.Exclude private Device device;

  @JsonIgnore @NonNull private final String objectId;

  @JsonIgnore @EqualsAndHashCode.Exclude Object value;

  @JsonIgnore
  public abstract EntityClass getClassName();

  public boolean setValue(Object value) {
    boolean valueChanged = !Objects.equals(this.value, value);

    this.value = value;

    return valueChanged;
  }
}
