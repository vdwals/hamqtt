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
@Jacksonized
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class Switch extends AbstractEntity {
    Boolean optimistic, enabledByDefault, retain;
    
    String payloadOn, payloadOff, stateOn, stateOff;
    
    @Override
    public EntityClass getClassName() {
        return EntityClass.SWITCH;
    }
    
    @SuppressWarnings("unused")
    public String getCommandTopic() {
        return getRelativeTopic(TopicGenerator.COMMAND_TOPIC);
    }
}
