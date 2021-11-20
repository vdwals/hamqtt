package de.vdw.it.hamqtt.services;

import de.vdw.it.hamqtt.IMqttUpdateListener;
import de.vdw.it.hamqtt.HomeAssistantMQTTService;
import de.vdw.it.hamqtt.Settings;
import de.vdw.it.hamqtt.availability.AvailabilityEnum;
import de.vdw.it.hamqtt.devices.Device;
import de.vdw.it.hamqtt.devices.binarySensor.BinarySensor;
import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.client.mqttv3.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
@Slf4j
public class MqttService implements HomeAssistantMQTTService {
    public static final String   OBJECT_ID = "connection";
    @NonNull            Settings settings;
    
    final TopicGenerator  topicGenerator  = new TopicGenerator();
    final ValueGenerator  valueGenerator  = new ValueGenerator(this.topicGenerator);
    final ConfigGenerator configGenerator = new ConfigGenerator(this.topicGenerator);
    
    final List<IMqttUpdateListener> listener = new ArrayList<>();
    
    MqttConnectOptions options;
    MqttClient         mqtt;
    
    String configTopic;
    String configMessage;
    
    List<Device> devices = new ArrayList<>();
    
    public void addDevice(Device device) {
        this.devices.add(device);
    }
    
    public void addDevices(Collection<Device> devices) {
        this.devices.addAll(devices);
    }
    
    public void addListener(IMqttUpdateListener mqttUpdateListener) {
        this.listener.add(mqttUpdateListener);
    }
    
    private void buildServerSensor() {
        Device serverSensor = new Device("server");
        serverSensor.addEntity(BinarySensor.builder()
                                           .name(this.settings.getSensorName())
                                           .deviceClass(BinarySensor.DeviceClass.connectivity)
                                           .objectId(OBJECT_ID)
                                           .build());
        
        Map<String, String> configs = this.configGenerator.getConfigs(serverSensor,
                                                                      this.settings.getDiscoveryTopic(),
                                                                      this.settings.getBaseTopic());
        this.configTopic   = configs.keySet().stream().findFirst().get();
        this.configMessage = configs.get(this.configTopic);
        
        this.devices.add(serverSensor);
        serverSensor.updateValue(OBJECT_ID, AvailabilityEnum.ONLINE);
        
        log.info(String.format("Sensor generated: %s", serverSensor));
    }
    
    public void connect() {
        buildServerSensor();
        
        this.options = new MqttConnectOptions();
        
        if (StringUtils.isNotBlank(this.settings.getMqttUsername()) &&
            this.settings.getMqttPassword().length > 0) {
            this.options.setUserName(this.settings.getMqttUsername());
            this.options.setPassword(this.settings.getMqttPassword());
            this.options.setWill(this.configTopic, this.configMessage.getBytes(), 0, false);
        }
        
        try {
            this.mqtt = new MqttClient(String.format("tcp://%s:%s",
                                                     this.settings.getMqttHost(),
                                                     this.settings.getMqttPort()),
                                       this.settings.getSensorName());
            this.mqtt.setCallback(this);
            
            this.mqtt.connect(this.options);
            
            publishConfigs();
            publishValues();
            
            listener.forEach(IMqttUpdateListener::connected);
        } catch (MqttException e) {
            log.error(e.getMessage(), e);
        }
    }
    
    @Override
    public void connectionLost(Throwable cause) {
        listener.forEach(IMqttUpdateListener::connectionLost);
    }
    
    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // TODO Auto-generated method stub
        
    }
    
    public void disconnect() {
        try {
            this.mqtt.disconnect();
            listener.forEach(IMqttUpdateListener::disconnected);
        } catch (MqttException e) {
            log.error(e.getMessage(), e);
        }
    }
    
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        listener.forEach(listener -> listener.received(topic, message));
    }
    
    public int publishConfigs() {
        AtomicInteger counter = new AtomicInteger();
        this.devices.forEach(node -> {
            this.configGenerator.getConfigs(node,
                                            this.settings.getDiscoveryTopic(),
                                            this.settings.getBaseTopic())
                                .forEach((topic, configJson) -> {
                                    publishMessageWhileNoError(topic,
                                                               configJson.getBytes(StandardCharsets.UTF_8),
                                                               counter);
                                });
        });
        
        return counter.get();
    }
    
    private void publishMessageWhileNoError(String topic, byte[] message, AtomicInteger counter) {
        if (counter.get() != -1) {
            try {
                String messageString = new String(message, StandardCharsets.UTF_8);
                if (messageString.length() > 255) {
                    log.warn("Message exceeds limit of 255 characters {}", messageString);
                }
                this.mqtt.publish(topic, new MqttMessage(message));
                counter.incrementAndGet();
            } catch (MqttException e) {
                log.error(e.getMessage(), e);
                counter.set(-1);
            }
        }
    }
    
    public int publishValues() {
        AtomicInteger counter = new AtomicInteger();
        this.devices.forEach(node -> {
            this.valueGenerator.getValues(node, this.settings.getBaseTopic())
                               .forEach((topic, json) -> {
                                   publishMessageWhileNoError(topic, json, counter);
                               });
        });
        return counter.get();
    }
}
