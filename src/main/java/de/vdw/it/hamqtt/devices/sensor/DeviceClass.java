package de.vdw.it.hamqtt.devices.sensor;

public enum DeviceClass {
  /** Generic on/off. This is the default and doesn’t need to be set. */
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
