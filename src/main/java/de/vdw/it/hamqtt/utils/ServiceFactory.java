package de.vdw.it.hamqtt.utils;

import de.vdw.it.hamqtt.HomeAssistantMQTTService;
import de.vdw.it.hamqtt.Settings;
import de.vdw.it.hamqtt.services.MqttService;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;

@UtilityClass
public class ServiceFactory {
    
    /**
     * Creates a new MQTT-Service connection
     *
     * @param mqttHost       Host name or IP of MQTT Broker Host
     * @param mqttPort       Port of MQTT Broker Host
     * @param mqttUsername   Username for MQTT Broker authentication
     * @param mqttPassword   Password for MQTT Broker authentication
     * @param baseTopic      Default topic where the EntityGroup values will be published
     * @param discoveryTopic Topic where the EntityGroup configuration is published and is looked up by
     *                       home assistant
     * @param sensorName     Name of your Sensor connecting with this service to check the
     *                       availability status.
     * @return MQTT-Service ready to connect.
     */
    public HomeAssistantMQTTService getMqttService(String mqttHost,
                                                   String mqttPort,
                                                   String mqttUsername,
                                                   char[] mqttPassword,
                                                   String baseTopic,
                                                   String discoveryTopic,
                                                   String sensorName) {
        Settings.SettingsBuilder settingsBuilder = Settings.builder().mqttHost(mqttHost);
        if (StringUtils.isNotBlank(baseTopic)) {
            settingsBuilder.baseTopic(baseTopic);
        }
        if (StringUtils.isNotBlank(discoveryTopic)) {
            settingsBuilder.discoveryTopic(discoveryTopic);
        }
        if (StringUtils.isNotBlank(sensorName)) {
            settingsBuilder.sensorName(sensorName);
        }
        if (StringUtils.isNotBlank(mqttPort)) {
            settingsBuilder.mqttPort(mqttPort);
        }
        if (StringUtils.isNotBlank(mqttUsername)) {
            settingsBuilder.mqttUsername(mqttUsername);
        }
        if (mqttPassword != null) {
            settingsBuilder.mqttPassword(mqttPassword);
        }
        
        return new MqttService(settingsBuilder.build());
    }
}
