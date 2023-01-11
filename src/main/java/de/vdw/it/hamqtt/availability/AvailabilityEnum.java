package de.vdw.it.hamqtt.availability;

import de.vdw.it.hamqtt.EnumValue;
import de.vdw.it.hamqtt.config.Constants;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum AvailabilityEnum implements EnumValue {
  ONLINE, OFFLINE;

  public byte[] toBytes() {
    return toString().getBytes(Constants.charset);
  }

  @Override
  public String toString() {
    return name().toLowerCase();
  }
}
