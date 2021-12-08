package de.vdw.it.hamqtt.devices;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public abstract class AbstractSensorEntity extends AbstractAvailabilityEntity {

  @Getter private Boolean enabledByDefault;

  @Getter private Long expireAfter;

  @Getter private Boolean forceUpdate;

  public EntityClass getClassName() {
    return EntityClass.SENSOR;
  }
}
