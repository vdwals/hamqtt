package de.vdw.it.hamqtt;

import de.vdw.it.hamqtt.devices.Device;
import org.eclipse.paho.client.mqttv3.MqttCallback;

import java.util.Collection;

public interface HomeAssistantMQTTService extends MqttCallback {
  @SuppressWarnings("unused")
  void addDevice(Device device);
  
  void addCommandListener(ICommandListener commandListener);

  @SuppressWarnings("unused")
  void addListener(IMqttUpdateListener mqttUpdateListener);

  void connect();

  void disconnect();

  int publishConfigs();

  int publishValues();
  
  @SuppressWarnings("unused")
  int publishValues(boolean retain);
}
