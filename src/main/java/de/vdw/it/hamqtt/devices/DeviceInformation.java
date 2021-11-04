package de.vdw.it.hamqtt.devices;

import java.util.List;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Builder
@Value
@Jacksonized
public class DeviceInformation {
  List<String> connections;
  List<String> identifiers;
  String manufacturer;
  String model;
  String suggested_area;
  String name;
  String swVersion;
  String viaDevice;
}
