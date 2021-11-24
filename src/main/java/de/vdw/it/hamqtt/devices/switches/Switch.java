package de.vdw.it.hamqtt.devices.switches;

import de.vdw.it.hamqtt.devices.AbstractEntity;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.services.TopicGenerator;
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
  Boolean optimistic, enabledByDefault, retain;
  String payloadOn, payloadOff, stateOn, stateOff;

  @Override
  public EntityClass getClassName() {
    return EntityClass.SWITCH;
  }

  public String getCommandTopic() {
    return getRelativeTopic(TopicGenerator.buildTopic(getObjectId(), TopicGenerator.COMMAND_TOPIC));
  }
}
