package de.vdw.it.hamqtt.devices.sensor;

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
public class Sensor extends AbstractSensor {
  String lastResetTopic;

  String lastResetValueTemplate;

  StateClass stateClass;

  String unit_of_measurement;

  @Override
  public String getClassName() {
    return "sensor";
  }
}
