package de.vdw.it.hamqtt.devices.binarySensor;

import de.vdw.it.hamqtt.devices.AbstractSensorEntity;
import de.vdw.it.hamqtt.devices.EntityClass;
import de.vdw.it.hamqtt.devices.IDeviceClass;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Value;
import lombok.experimental.SuperBuilder;
import lombok.extern.jackson.Jacksonized;

@Value
@SuperBuilder
@Jacksonized
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BinarySensor extends AbstractSensorEntity {
    
    @SuppressWarnings("unused")
    public enum DeviceClass implements IDeviceClass {
        /**
         * Generic on/off. This is the default and doesn't need to be set.
         */
        None,
        /**
         * on means low, off means normal
         */
        battery,
        /**
         * on means charging, off means not charging
         */
        battery_charging,
        /**
         * on means cold, off means normal
         */
        cold,
        /**
         * on means connected, off means disconnected
         */
        connectivity,
        /**
         * on means open, off means closed
         */
        door,
        garage_door,
        gas,
        heat,
        light,
        lock,
        moisture,
        motion,
        moving,
        occupancy,
        opening,
        plug,
        presence,
        problem,
        safety,
        smoke,
        sound,
        vibration,
        window,
        power
    }
    
    DeviceClass deviceClass;
    
    Integer offDelay;
    
    String payloadOff;
    
    String payloadOn;
    
    @Override
    public EntityClass getClassName() {
        return EntityClass.BINARY_SENSOR;
    }
}
