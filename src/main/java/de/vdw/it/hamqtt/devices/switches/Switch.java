package de.vdw.it.hamqtt.devices.switches;

import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.services.TopicGenerator;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Value;
import lombok.experimental.SuperBuilder;
import lombok.extern.jackson.Jacksonized;

@Value
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class Switch extends AbstractEntity {
  private static final String ON = "ON";
  private static final String OFF = "OFF";

  Boolean optimistic, enabledByDefault, retain;

  @Builder.Default String payloadOn = ON;
  @Builder.Default String payloadOff = OFF;
  @Builder.Default String stateOn = ON;
  @Builder.Default String stateOff = OFF;

  @Override
  public EntityClass getClassName() {
    return EntityClass.SWITCH;
  }

  public String getCommandTopic() {
    return getRelativeTopic(TopicGenerator.buildTopic(getObjectId(), TopicGenerator.COMMAND_TOPIC));
  }
}
