package de.vdw.it.hamqtt.devices;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import de.vdw.it.hamqtt.availability.Availability;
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

  @JsonIgnore @EqualsAndHashCode.Exclude List<AbstractConfig> configs = new LinkedList<>();

  @JsonIgnore @NonNull String nodeId;

  @JsonIgnore @EqualsAndHashCode.Exclude @ToString.Exclude Device viaDevice;

  @Singular @JsonIgnore Set<Availability> defaultAvailabilities;

  public void addAvailability(Availability availability) {
    this.defaultAvailabilities.add(availability);

    getEntities().forEach(entity -> entity.addAvailability(availability));
  }

  public Stream<AbstractEntity> getEntities() {
    return configs.stream()
        .filter(config -> config instanceof AbstractEntity)
        .map(config -> (AbstractEntity) config);
  }

  public void addEntity(AbstractEntity entity) {
    configs.add(entity);

    // Set device and availability to attached entity
    entity.setDevice(this);
    defaultAvailabilities.forEach(entity::addAvailability);
  }

  public Optional<AbstractConfig> getConfigByObjectId(String objectId) {
    return configs.stream().filter(entity -> entity.getObjectId().equals(objectId)).findFirst();
  }

  public Optional<AbstractEntity> getEntityByUniqueId(String uniqueId) {
    return getEntities().filter(entity -> entity.getUniqueId().equals(uniqueId)).findFirst();
  }

  public String getViaDevice() {
    if (viaDevice == null) {
      return null;
    }
    return viaDevice.getIdentifiers().get(0);
  }

  @JsonIgnore
  public Map<String, Object> getEntityValues() {
    return getEntities()
        .filter(entity -> entity.getValue() != null)
        .collect(Collectors.toMap(AbstractEntity::getObjectId, AbstractEntity::getValue));
  }
}
