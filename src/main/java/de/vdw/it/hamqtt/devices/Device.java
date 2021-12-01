package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import de.vdw.it.hamqtt.availability.Availability;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import lombok.Builder;
import lombok.NonNull;
import lombok.Singular;
import lombok.Value;

import java.util.*;
import java.util.stream.Collectors;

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

  @JsonIgnore List<AbstractEntity> entities = new LinkedList<>();

  @JsonIgnore @NonNull String nodeId;

  @JsonIgnore Device viaDevice;

  @Singular @JsonIgnore @Builder.Default Set<Availability> defaultAvailabilities = new HashSet<>();

  public void addAvailability(Availability availability) {
    this.defaultAvailabilities.add(availability);

    entities.forEach(entity -> entity.addAvailability(availability));
  }

  public void addEntity(AbstractEntity entity) {
    entities.add(entity);

    // Set device and availability to attached entity
    entity.setDevice(this);
    defaultAvailabilities.forEach(entity::addAvailability);
  }

  public Optional<AbstractEntity> getEntityByObjectId(String objectId) {
    return entities.stream().filter(entity -> entity.getObjectId().equals(objectId)).findFirst();
  }

  @SuppressWarnings("unused")
  public Optional<AbstractEntity> getEntityByUniqueId(String uniqueId) {
    return entities.stream().filter(entity -> entity.getUniqueId().equals(uniqueId)).findFirst();
  }

  @SuppressWarnings("unused")
  public String getViaDevice() {
    if (viaDevice == null) {
      return null;
    }
    return viaDevice.getIdentifiers().get(0);
  }

  @JsonIgnore
  public Map<String, Object> getEntityValues() {
    return getEntities().stream()
        .filter(entity -> entity.getValue() != null)
        .collect(Collectors.toMap(AbstractEntity::getObjectId, AbstractEntity::getValue));
  }
}
