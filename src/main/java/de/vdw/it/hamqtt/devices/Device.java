package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import de.vdw.it.hamqtt.availability.Availability;
import de.vdw.it.hamqtt.devices.entities.AbstractAvailabilityEntity;
import de.vdw.it.hamqtt.devices.entities.AbstractEntity;
import lombok.*;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Builder
@Value
public class Device {
  @Singular
  @JsonProperty("cns")
  List<List<String>> connections;

  @Singular
  @JsonProperty("ids")
  List<String> identifiers;

  @JsonProperty("cu")
  String configurationUrl;

  @JsonProperty("mf")
  String manufacturer;

  @JsonProperty("mdl")
  String model;

  @JsonProperty("sa")
  String suggestedArea;

  String name;

  @JsonProperty("sw")
  String swVersion;

  @JsonIgnore @EqualsAndHashCode.Exclude List<AbstractEntity> entities = new LinkedList<>();

  @JsonIgnore @NonNull String nodeId;

  @JsonIgnore @EqualsAndHashCode.Exclude @ToString.Exclude Device viaDevice;

  @Singular @JsonIgnore Set<Availability> defaultAvailabilities;

  public void addAvailability(Availability availability) {
    this.defaultAvailabilities.add(availability);

    getAvailabilityEntityStream().forEach(entity -> entity.addAvailability(availability));
  }

  @JsonIgnore
  public Stream<AbstractAvailabilityEntity> getAvailabilityEntityStream() {
    return entities.stream()
        .filter(config -> config instanceof AbstractAvailabilityEntity)
        .map(config -> (AbstractAvailabilityEntity) config);
  }

  public void addEntity(AbstractEntity entity) {
    entities.add(entity);

    // Set device and availability to attached entity
    entity.setDevice(this);
    if (entity instanceof AbstractAvailabilityEntity availabilityEntity) {
      defaultAvailabilities.forEach(availabilityEntity::addAvailability);
    }
  }
  
  public Optional<AbstractEntity> getConfigByObjectId(String objectId) {
    return entities.stream().filter(entity -> entity.getObjectId().equals(objectId)).findFirst();
  }

  public Optional<AbstractAvailabilityEntity> getEntityByUniqueId(String uniqueId) {
    return getAvailabilityEntityStream()
        .filter(entity -> entity.getUniqueId().equals(uniqueId))
        .findFirst();
  }

  public String getViaDevice() {
    if (viaDevice == null) {
      return null;
    }
    return viaDevice.getIdentifiers().get(0);
  }

  @JsonIgnore
  public Map<String, Object> getEntityValues() {
    return getAvailabilityEntityStream()
        .filter(entity -> entity.getValue() != null)
        .collect(
            Collectors.toMap(
                AbstractAvailabilityEntity::getObjectId, AbstractAvailabilityEntity::getValue));
  }
}
