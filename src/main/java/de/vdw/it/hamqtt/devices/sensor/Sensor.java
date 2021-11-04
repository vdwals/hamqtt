package de.vdw.it.hamqtt.devices.sensor;

import de.vdw.it.hamqtt.devices.AbstractSensorEntity;
import de.vdw.it.hamqtt.devices.IDeviceClass;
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
public class Sensor extends AbstractSensorEntity {

  public enum DeviceClass implements IDeviceClass {
    /** Generic on/off. This is the default and doesn't need to be set. */
    None,
    /** Percentage of battery that is left. */
    battery,
    current,
    energy,
    humidity,
    illuminance,
    signal_strenght,
    temperature,
    power,
    power_factor,
    pressure,
    timestamp,
    voltage,
    carbon_monoxide,
    carbon_dioxide;
  }

  DeviceClass deviceClass;

  String lastResetTopic;

  String lastResetValueTemplate;

  StateClass stateClass;

  String unit_of_measurement;

  @Override
  public String getClassName() {
    return "sensor";
  }
}
