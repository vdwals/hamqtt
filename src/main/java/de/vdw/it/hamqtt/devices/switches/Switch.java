package de.vdw.it.hamqtt.devices.switches;

import de.vdw.it.hamqtt.devices.AbstractCommandEntity;
import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.utils.TopicUtils;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Value;
import lombok.experimental.SuperBuilder;

@Value
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class Switch extends AbstractCommandEntity {
  @Builder.Default String payloadOn = ON;
  @Builder.Default String payloadOff = OFF;
  @Builder.Default String stateOn = ON;
  @Builder.Default String stateOff = OFF;

  @Override
  public EntityClass getClassName() {
    return EntityClass.SWITCH;
  }

}
