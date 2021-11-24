package de.vdw.it.hamqtt.devices;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.util.Objects;

import static de.vdw.it.hamqtt.utils.JsonUtils.toJsonTemplate;

@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public abstract class AbstractSensorEntity extends AbstractEntity {

  @Getter private Boolean enabledByDefault;

  @Getter private Integer expireAfter;

  @Getter private Boolean forceUpdate;

  private String valueTemplate;

  @SuppressWarnings("unused")
  public String getValueTemplate() {
    return Objects.requireNonNullElseGet(
        toJsonTemplate(this.valueTemplate), () -> toJsonTemplate(this.getObjectId()));
  }

  public EntityClass getClassName() {
    return EntityClass.SENSOR;
  }
}
