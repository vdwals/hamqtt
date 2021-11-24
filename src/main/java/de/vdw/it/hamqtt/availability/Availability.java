package de.vdw.it.hamqtt.availability;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

@SuppressWarnings("unused")
@Builder
@Value
public class Availability {

  @NonNull String topic;
  @Builder.Default @NonNull String payloadAvailable = AvailabilityEnum.ONLINE.getValue();
  @Builder.Default @NonNull String payloadNotAvailable = AvailabilityEnum.OFFLINE.getValue();
}
