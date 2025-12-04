package com.example.ventilacion;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat; // Importante para usar colores definidos

import com.google.firebase.firestore.FirebaseFirestore;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import java.util.HashMap;
import java.util.Map;
import java.util.Date;

public class MainActivity extends AppCompatActivity implements MqttCallbackListener {

    // --- CREDENCIALES ---
    final String BROKER = "ssl://68ecfc5bd8754c3187d5be59eaae8817.s1.eu.hivemq.cloud:8883"; // ⚠️ PON TUS DATOS
    final String USER = "Vicente";
    final String PASS = "Hola1234";

    // --- VARIABLES UI ---
    TextView valTurbinaIn, valTurbinaOut, valCo2, valTemp, txtStatus, txtLogs;
    Button btnInOn, btnInOff, btnOutOn, btnOutOff;

    MqttManager mqttManager;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. Vincular Elementos Visuales
        valTurbinaIn = findViewById(R.id.valTurbinaIn);
        valTurbinaOut = findViewById(R.id.valTurbinaOut);
        valCo2 = findViewById(R.id.valCo2);
        valTemp = findViewById(R.id.valTemp);
        txtStatus = findViewById(R.id.txtConnectionStatus);
        txtLogs = findViewById(R.id.txtLogs);

        btnInOn = findViewById(R.id.btnInOn);
        btnInOff = findViewById(R.id.btnInOff);
        btnOutOn = findViewById(R.id.btnOutOn);
        btnOutOff = findViewById(R.id.btnOutOff);

        // 2. Iniciar Firebase
        db = FirebaseFirestore.getInstance();

        // 3. Iniciar MQTT
        mqttManager = new MqttManager(getApplicationContext(), BROKER, this);
        mqttManager.connect(USER, PASS);

        // 4. Configurar Botones
        setupButtons();
    }

    private void setupButtons() {
        btnInOn.setOnClickListener(v -> enviarComando("hvac/turbina/in/set", "on"));
        btnInOff.setOnClickListener(v -> enviarComando("hvac/turbina/in/set", "off"));

        btnOutOn.setOnClickListener(v -> enviarComando("hvac/turbina/out/set", "on"));
        btnOutOff.setOnClickListener(v -> enviarComando("hvac/turbina/out/set", "off"));
    }

    private void enviarComando(String topic, String cmd) {
        mqttManager.publish(topic, cmd);

        // Guardar Auditoría en Firebase
        Map<String, Object> log = new HashMap<>();
        log.put("accion", cmd.toUpperCase() + " -> " + topic);
        log.put("fecha", new Date());

        db.collection("auditoria").add(log);
        addLog("📤 Enviado: " + cmd);
    }

    // --- RESPUESTAS DE MQTT ---

    @Override
    public void onConnected() {
        runOnUiThread(() -> {
            txtStatus.setText("✅ SISTEMA ONLINE");
            txtStatus.setTextColor(ContextCompat.getColor(this, R.color.neon_green));
            mqttManager.subscribe("hvac/#");
            addLog("Conectado a la nube.");
        });
    }

    @Override
    public void onMessageReceived(String topic, MqttMessage message) {
        String msg = new String(message.getPayload());

        runOnUiThread(() -> {
            // TURBINA INYECCIÓN
            if(topic.contains("turbina/in")) {
                valTurbinaIn.setText(msg.toUpperCase());
                if(msg.equals("on")) {
                    valTurbinaIn.setTextColor(ContextCompat.getColor(this, R.color.neon_cyan));
                    valTurbinaIn.setShadowLayer(15, 0, 0, ContextCompat.getColor(this, R.color.neon_cyan));
                } else {
                    valTurbinaIn.setTextColor(ContextCompat.getColor(this, R.color.text_gray));
                    valTurbinaIn.setShadowLayer(0, 0, 0, 0); // Quitar brillo
                }
            }

            // TURBINA EXTRACCIÓN
            else if(topic.contains("turbina/out")) {
                valTurbinaOut.setText(msg.toUpperCase());
                if(msg.equals("on")) {
                    valTurbinaOut.setTextColor(ContextCompat.getColor(this, R.color.neon_cyan));
                    valTurbinaOut.setShadowLayer(15, 0, 0, ContextCompat.getColor(this, R.color.neon_cyan));
                } else {
                    valTurbinaOut.setTextColor(ContextCompat.getColor(this, R.color.text_gray));
                    valTurbinaOut.setShadowLayer(0, 0, 0, 0);
                }
            }

            // CO2
            else if(topic.contains("co2")) {
                valCo2.setText(msg + " PPM");
                try {
                    int val = Integer.parseInt(msg);
                    if(val > 1000) valCo2.setTextColor(ContextCompat.getColor(this, R.color.neon_red));
                    else valCo2.setTextColor(ContextCompat.getColor(this, R.color.neon_green));
                } catch(Exception e){}
            }

            // TEMPERATURA
            else if(topic.contains("temp")) {
                valTemp.setText(msg + "°C");
            }
        });
    }

    @Override
    public void onConnectionFailure(Throwable error) {
        runOnUiThread(() -> {
            txtStatus.setText("❌ ERROR CONEXIÓN");
            txtStatus.setTextColor(ContextCompat.getColor(this, R.color.neon_red));
            addLog("Error: " + error.getMessage());
        });
    }

    @Override
    public void onConnectionLost() {
        runOnUiThread(() -> {
            txtStatus.setText("⚠️ DESCONECTADO");
            txtStatus.setTextColor(ContextCompat.getColor(this, R.color.neon_yellow));
        });
    }

    private void addLog(String txt) {
        txtLogs.setText("> " + txt + "\n" + txtLogs.getText());
    }
}