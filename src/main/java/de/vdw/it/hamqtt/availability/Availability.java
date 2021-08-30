package de.vdw.it.hamqtt.availability;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Builder
@Jacksonized
@Value
public class Availability {
  public static final String ONLINE = "online";
  public static final String OFFLINE = "offline";

  @NonNull String topic;
  @Builder.Default @NonNull String payloadAvailable = ONLINE;
  @Builder.Default @NonNull String payloadNotAvailable = OFFLINE;
}
