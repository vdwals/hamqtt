package de.vdw.it.hamqtt.availability;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Builder
@Jacksonized
@Value
public class Availability {
  @NonNull String topic;
  @Builder.Default String payloadAvailable = "online";
  @Builder.Default String payloadNotAvailable = "offline";
}
