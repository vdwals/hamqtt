package de.vdw.it.hamqtt;

import de.vdw.it.hamqtt.devices.Device;
import org.eclipse.paho.client.mqttv3.MqttCallback;

import java.util.Collection;

public interface HomeAssistantMQTTService extends MqttCallback {
  void addDevice(Device device);
  
  void addCommandListener(ICommandListener commandListener);

  void addListener(IMqttUpdateListener mqttUpdateListener);

  void connect();

  void disconnect();
  
  void publishConfigs();
  
  void publishValues();
  
  void publishValues(boolean retain);
}
