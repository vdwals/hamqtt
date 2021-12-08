package de.vdw.it.hamqtt.devices;

import de.vdw.it.hamqtt.utils.TopicUtils;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public abstract class AbstractCommandEntity extends AbstractEntity {
  protected static String ON = "ON";
  protected static String OFF = "OFF";

  Boolean optimistic, enabledByDefault, retain;

  String commandTopic;

  public String getCommandTopic() {
    if (commandTopic != null) return commandTopic;

    return getRelativeTopic(TopicUtils.buildTopic(getObjectId(), TopicUtils.COMMAND_TOPIC));
  }
}
