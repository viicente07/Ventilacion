package com.example.ventilacion;

import org.eclipse.paho.client.mqttv3.MqttMessage;

public interface MqttCallbackListener {
    void onConnected();
    void onConnectionFailure(Throwable error);
    void onMessageReceived(String topic, MqttMessage message);
    void onConnectionLost();
}