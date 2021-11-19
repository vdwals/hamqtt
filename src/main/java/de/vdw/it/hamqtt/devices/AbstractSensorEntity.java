package de.vdw.it.hamqtt.devices;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.util.Objects;

@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public abstract class AbstractSensorEntity extends AbstractEntity {
    
    @Getter private Boolean enabledByDefault;
    
    @Getter private Integer expireAfter;
    
    @Getter private Boolean forceUpdate;
    
    private String valueTemplate;
    
    public String getValueTemplate() {
        return Objects.requireNonNullElseGet(this.valueTemplate,
                                             () -> String.format("{{ value_json.%s }}",
                                                                 this.getJsonObjectId()));
    }
}
