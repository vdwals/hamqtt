package de.vdw.it.hamqtt.availability;

import lombok.AllArgsConstructor;

import java.nio.charset.StandardCharsets;

@AllArgsConstructor
public enum AvailabilityEnum {
  ONLINE,
  OFFLINE;

  public String toString() {
    return name().toLowerCase();
  }

  public byte[] toBytes() {
    return toString().getBytes(StandardCharsets.UTF_8);
  }
}
