package de.vdw.it.hamqtt.commands;

import lombok.EqualsAndHashCode;
import lombok.Value;
import lombok.extern.log4j.Log4j2;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.javalite.async.Command;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

@EqualsAndHashCode(callSuper = false)
@Value
@Log4j2
public class MqttCommand extends Command {
  Map<String, Set<byte[]>> messages;
  MqttClient mqttClient;
  boolean retain;

  @Override
  public void execute() {
    if (!mqttClient.isConnected()) {
      try {
        mqttClient.connect();
      } catch (MqttException e) {
        log.error(e.getMessage(), e);
      }
    }
    log.debug("Publishing {} messages to {} topics.", messages.values().size(), messages.size());

    AtomicInteger counter = new AtomicInteger();

    messages.forEach(
        (topic, messageSet) ->
            messageSet.forEach(
                message -> {
                  String messageString = new String(message, StandardCharsets.UTF_8);
                  if (messageString.length() > 255) {
                    log.warn("Message exceeds limit of 255 characters {}", messageString);
                  }

                  try {

                    log.trace("Publishing message {}", counter.get());
                    this.mqttClient.publish(topic, message, 0, retain);
                    log.trace("Message published: {}", counter.getAndIncrement());

                  } catch (MqttException e) {
                    log.error(e.getMessage(), e);
                  }
                }));
  }
}
