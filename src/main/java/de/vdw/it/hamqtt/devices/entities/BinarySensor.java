package de.vdw.it.hamqtt.devices.entities;

import de.vdw.it.hamqtt.devices.AbstractSensorEntity;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.devices.IDeviceClass;
import lombok.Builder;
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
public class BinarySensor extends AbstractSensorEntity {

  public enum Payload {
    ON,
    OFF;

    public String toString() {
      return name();
    }
  }

  public enum DeviceClass implements IDeviceClass {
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
    power
  }

  DeviceClass deviceClass;

  Integer offDelay;

  /**
   * The string that represents the off state. It will be compared to the message in the state_topic
   * (see value_template for details)
   */
  String payloadOff;

  /**
   * The string that represents the on state. It will be compared to the message in the state_topic
   * (see value_template for details)
   */
  String payloadOn;

  @Override
  public void setValue(Object value) {
    // Set string of value if type is payload
    if (value instanceof Payload) {
      super.setValue(((Payload) value).toString());
    } else {
      super.setValue(value);
    }
  }

  @Override
  public EntityClass getClassName() {
    return EntityClass.BINARY_SENSOR;
  }
}
