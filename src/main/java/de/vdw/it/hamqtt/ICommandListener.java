package de.vdw.it.hamqtt;

import de.vdw.it.hamqtt.devices.Device;

import java.util.List;

public interface ICommandListener {

  void received(String topic, byte[] message);

  List<Device> getDevices();
}
