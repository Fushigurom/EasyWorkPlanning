package com.saulnier.easyworkplanning;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import com.saulnier.easyworkplanning.BuildConfig;

public class MainActivity extends AppCompatActivity {

    private TextView textPlanning;
    private String bearerToken;

    private static final String BASE_URL    = "https://eu-west-3.api.easyatwork.com";
    private static final String CUSTOMER_ID = BuildConfig.CUSTOMER_ID;
    private static final String EMPLOYEE_ID = BuildConfig.EMPLOYEE_ID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        textPlanning = findViewById(R.id.textPlanning);

        // Récupérer le token sauvegardé
        bearerToken = getSharedPreferences("easywork_prefs", MODE_PRIVATE)
                .getString("bearer_token", null);

        if (bearerToken == null) {
            // Pas de token → aller au login
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        textPlanning.setText("Chargement du planning...");
        fetchShifts();
    }

    private void fetchShifts() {
        LocalDateTime now  = LocalDateTime.now();
        // À partir d'aujourd'hui jusqu'à dans 30 jours
        LocalDateTime from = now.withHour(0).withMinute(0).withSecond(0);
        LocalDateTime to   = now.plusDays(30).withHour(23).withMinute(59).withSecond(59);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String url = BASE_URL + "/customers/" + CUSTOMER_ID +
                "/employees/" + EMPLOYEE_ID +
                "/shifts?per_page=500" +
                "&from=" + from.format(fmt).replace(" ", "%20") +
                "&to="   + to.format(fmt).replace(" ", "%20");

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer " + bearerToken)
                .addHeader("Accept", "application/json")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        textPlanning.setText("Erreur réseau : " + e.getMessage())
                );
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.code() == 401) {
                    // Token expiré → retour login
                    getSharedPreferences("easywork_prefs", MODE_PRIVATE)
                            .edit().remove("bearer_token").apply();
                    runOnUiThread(() -> {
                        startActivity(new Intent(MainActivity.this, LoginActivity.class));
                        finish();
                    });
                    return;
                }

                try {
                    String body = response.body().string();
                    JSONObject json = new JSONObject(body);
                    JSONArray shifts = json.getJSONArray("data");

                    StringBuilder sb = new StringBuilder();
                    DateTimeFormatter display = DateTimeFormatter.ofPattern("dd/MM HH:mm");
                    DateTimeFormatter parse   = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

                    for (int i = 0; i < shifts.length(); i++) {
                        JSONObject shift = shifts.getJSONObject(i);
                        LocalDateTime start = LocalDateTime.parse(
                                shift.getString("from").substring(0, 19), parse);
                        LocalDateTime end = LocalDateTime.parse(
                                shift.getString("to").substring(0, 19), parse);
                        sb.append(start.format(display))
                                .append(" → ")
                                .append(end.format(display))
                                .append("\n");
                    }

                    runOnUiThread(() -> textPlanning.setText(sb.toString()));

                } catch (Exception e) {
                    runOnUiThread(() ->
                            textPlanning.setText("Erreur parsing : " + e.getMessage())
                    );
                }
            }
        });
    }
}