package de.vdw.it.hamqtt.devices.entities;

import static de.vdw.it.hamqtt.utils.JsonUtils.toJsonTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.utils.TopicUtils;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Value;
import lombok.experimental.SuperBuilder;

/**
 * This entity can be used to create the same device trigger behaviour as with zigbee2mqtt.
 *
 * @author Dennis v. d. Wals
 *
 */
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Value
public class DeviceTriggerAction extends AbstractSensorEntity {
  private static final String DEFAULT_ICON = "mdi:gesture-double-tap";
  public static final String ACTION = "action";

  @JsonIgnore
  @EqualsAndHashCode.Exclude
  List<DeviceTrigger> deviceTriggers = new ArrayList<>();

  public void addDeviceTrigger(DeviceTrigger trigger) {
    this.deviceTriggers.add(trigger);
    trigger.setParentEntity(this);
    getDevice().addEntity(trigger);
  }

  @Override
  public EntityClass getClassName() {
    return EntityClass.SENSOR;
  }

  public Optional<DeviceTrigger> getDeviceTriggerByTypeAndSubtype(String type, String subtype) {
    return deviceTriggers.stream().filter(deviceTrigger -> deviceTrigger.getType().equals(type)
        && deviceTrigger.getSubtype().equals(subtype)).findFirst();
  }

  @Override
  @JsonProperty("ic")
  public String getIcon() {
    return Objects.requireNonNullElse(super.getIcon(), DEFAULT_ICON);
  }

  @Override
  @JsonProperty("stat_t")
  public String getStateTopic() {
    return TopicUtils.RELATIVE_TOPIC;
  }

  @Override
  @JsonProperty("val_tpl")
  public String getValueTemplate() {
    return toJsonTemplate(ACTION);
  }

  @Override
  public boolean setValue(Object trigger) {
    if (trigger instanceof DeviceTrigger dt)
      return setValue(dt.getType(), dt.getSubtype());

    return false;
  }

  public boolean setValue(String type, String subType) {
    return getDeviceTriggerByTypeAndSubtype(type, subType).isPresent();
  }
}
