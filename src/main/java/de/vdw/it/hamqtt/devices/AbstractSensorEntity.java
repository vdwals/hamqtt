package de.vdw.it.hamqtt.devices;

import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public abstract class AbstractSensorEntity extends AbstractEntity {

  Boolean enabledByDefault;

  Integer expireAfter;

  Boolean forceUpdate;

  String valueTemplate;

  public String getValueTemplate() {
    return ObjectUtils.getIfNull(this.valueTemplate,
        () -> String.format("{{ value_json.%s }}", this.objectId));
  }
}
