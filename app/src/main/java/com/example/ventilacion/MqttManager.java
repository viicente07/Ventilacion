package com.example.ventilacion;

import android.content.Context;
import android.util.Log;
import org.eclipse.paho.android.service.MqttAndroidClient;
import org.eclipse.paho.client.mqttv3.*;
import java.util.UUID;

public class MqttManager {
    private MqttAndroidClient client;
    private MqttCallbackListener listener;

    public MqttManager(Context context, String brokerUrl, MqttCallbackListener listener) {
        this.listener = listener;
        String clientId = UUID.randomUUID().toString();
        client = new MqttAndroidClient(context, brokerUrl, clientId);

        client.setCallback(new MqttCallback() {
            @Override
            public void connectionLost(Throwable cause) {
                if(listener != null) listener.onConnectionLost();
            }
            @Override
            public void messageArrived(String topic, MqttMessage message) {
                if(listener != null) listener.onMessageReceived(topic, message);
            }
            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {}
        });
    }

    public void connect(String user, String pass) {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setUserName(user);
        options.setPassword(pass.toCharArray());
        try {
            client.connect(options, null, new IMqttActionListener() {
                @Override
                public void onSuccess(IMqttToken asyncActionToken) {
                    if(listener != null) listener.onConnected();
                }
                @Override
                public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                    if(listener != null) listener.onConnectionFailure(exception);
                }
            });
        } catch (MqttException e) { e.printStackTrace(); }
    }

    public void subscribe(String topic) {
        try { client.subscribe(topic, 1); } catch (MqttException e) { e.printStackTrace(); }
    }

    public void publish(String topic, String msg) {
        try {
            MqttMessage message = new MqttMessage(msg.getBytes());
            client.publish(topic, message);
        } catch (MqttException e) { e.printStackTrace(); }
    }
}