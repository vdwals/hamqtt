package de.vdw.it.hamqtt.devices.binarySensor;

public enum DeviceClass {
  /** Generic on/off. This is the default and doesn’t need to be set. */
  None,
  /** on means low, off means normal */
  battery,
  /** on means charging, off means not charging */
  battery_charging,
  /** on means cold, off means normal */
  cold,
  /** on means connected, off means disconnected */
  connectivity,
  /** on means open, off means closed */
  door,
  garage_door,
  gas,
  heat,
  light,
  lock,
  moisture,
  motion,
  moving,
  occupancy,
  opening,
  plug,
  presence,
  problem,
  safety,
  smoke,
  sound,
  vibration,
  window,
  power;
}
