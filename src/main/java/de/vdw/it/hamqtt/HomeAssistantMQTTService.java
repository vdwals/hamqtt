package de.vdw.it.hamqtt;

import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.binarySensor.BinarySensor;
import de.vdw.it.hamqtt.services.ConfigGenerator;
import de.vdw.it.hamqtt.services.TopicGenerator;
import de.vdw.it.hamqtt.services.ValueGenerator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

public interface HomeAssistantMQTTService extends MqttCallback {
    void addDevice(Device device);
    
    void addDevices(Collection<Device> devices);
    
    void addListener(IMqttUpdateListener mqttUpdateListener);
    
    void connect();
    
    void disconnect();
    
    int publishConfigs();
    
    int publishValues();
    
    int publishValues(boolean retain);
}
