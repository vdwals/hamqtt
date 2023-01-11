package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.config.Constants;
import lombok.Value;

@Value
public class Message {
  String topic;
  byte[] payload;
  boolean retain;

  public String asString() {
    return new String(this.payload, Constants.charset);
  }
}
