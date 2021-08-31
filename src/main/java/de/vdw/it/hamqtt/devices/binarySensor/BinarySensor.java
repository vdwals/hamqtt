package de.vdw.it.hamqtt.devices.binarySensor;

import de.vdw.it.hamqtt.devices.AbstractSensor;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Value;
import lombok.experimental.SuperBuilder;
import lombok.extern.jackson.Jacksonized;

@Value
@SuperBuilder
@Jacksonized
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BinarySensor extends AbstractSensor {

  DeviceClass deviceClass;

  Integer offDelay;

  String payloadOff;

  String payloadOn;

  @Override
  public String getClassName() {
    return "binary_sensor";
  }
}
