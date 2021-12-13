package de.vdw.it.hamqtt.commands;

import de.vdw.it.hamqtt.ICommandListener;
import lombok.EqualsAndHashCode;
import lombok.Value;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.collections4.CollectionUtils;
import org.javalite.async.Command;

import java.util.List;
import java.util.Map;

@EqualsAndHashCode(callSuper = false)
@Value
@Log4j2
public class ClientCommand extends Command {
  Map<String, List<ICommandListener>> topicsMap;
  String topic;
  byte[] payload;

  @Override
  public void execute() {
    CollectionUtils.emptyIfNull(topicsMap.get(topic))
        .forEach(
            listener -> {
              log.debug("Publish message to listener.");
              log.trace("Listener: {}", listener);
              listener.received(topic, payload);
            });
  }
}
