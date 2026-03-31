package com.saulnier.easyworkplanning;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import com.saulnier.easyworkplanning.BuildConfig;

public class PlanningWidget extends AppWidgetProvider {

    private static final String BASE_URL    = "https://eu-west-3.api.easyatwork.com";
    private static final String CUSTOMER_ID = BuildConfig.CUSTOMER_ID;
    private static final String EMPLOYEE_ID = BuildConfig.EMPLOYEE_ID;

    private static final String[] JOURS = {"", "Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche"};
    private static final String[] MOIS  = {"", "janvier", "février", "mars", "avril", "mai", "juin",
            "juillet", "août", "septembre", "octobre", "novembre", "décembre"};

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) updateWidget(context, mgr, id);
    }

    private static LocalDateTime utcToLocal(String utcStr, DateTimeFormatter parse) {
        LocalDateTime utc = LocalDateTime.parse(utcStr.substring(0, 19), parse);
        ZonedDateTime zoned = utc.atZone(ZoneId.of("UTC")).withZoneSameInstant(ZoneId.systemDefault());
        return zoned.toLocalDateTime();
    }

    public static void updateWidget(Context context, AppWidgetManager mgr, int widgetId) {
        String token = context.getSharedPreferences("easywork_prefs", Context.MODE_PRIVATE)
                .getString("bearer_token", null);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_layout);

        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_hours, pi);

        if (token == null) {
            views.setTextViewText(R.id.widget_date, "Non connecté");
            views.setTextViewText(R.id.widget_hours, "Ouvre l'app");
            views.setTextViewText(R.id.widget_days_badge, "");
            views.setTextViewText(R.id.widget_next, "");
            mgr.updateAppWidget(widgetId, views);
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime to  = now.plusDays(30).withHour(23).withMinute(59).withSecond(59);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        String url = BASE_URL + "/customers/" + CUSTOMER_ID +
                "/employees/" + EMPLOYEE_ID +
                "/shifts?per_page=10&order_by=from&direction=asc" +
                "&from=" + now.format(fmt).replace(" ", "%20") +
                "&to="   + to.format(fmt).replace(" ", "%20");

        new OkHttpClient().newCall(new Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer " + token)
                .addHeader("Accept", "application/json")
                .build()
        ).enqueue(new Callback() {

            @Override
            public void onFailure(Call call, IOException e) {
                RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget_layout);
                v.setTextViewText(R.id.widget_date, "Erreur réseau");
                v.setTextViewText(R.id.widget_hours, "Réessaie plus tard");
                v.setTextViewText(R.id.widget_days_badge, "");
                v.setTextViewText(R.id.widget_next, "");
                mgr.updateAppWidget(widgetId, v);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget_layout);
                v.setOnClickPendingIntent(R.id.widget_hours, pi);

                try {
                    JSONArray shifts = new JSONObject(response.body().string()).getJSONArray("data");
                    DateTimeFormatter parse = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                    DateTimeFormatter heure = DateTimeFormatter.ofPattern("HH'h'mm");

                    if (shifts.length() == 0) {
                        v.setTextViewText(R.id.widget_date, "Aucun shift à venir");
                        v.setTextViewText(R.id.widget_hours, "—");
                        v.setTextViewText(R.id.widget_days_badge, "");
                        v.setTextViewText(R.id.widget_next, "");
                    } else {
                        JSONObject s1 = shifts.getJSONObject(0);
                        LocalDateTime d1 = utcToLocal(s1.getString("from"), parse);
                        LocalDateTime e1 = utcToLocal(s1.getString("to"), parse);

                        long jours = ChronoUnit.DAYS.between(now.toLocalDate(), d1.toLocalDate());
                        String badge = jours == 0 ? "Aujourd'hui" :
                                jours == 1 ? "Demain" :
                                        "Dans " + jours + " jours";

                        String dateStr = JOURS[d1.getDayOfWeek().getValue()] + " " +
                                d1.getDayOfMonth() + " " +
                                MOIS[d1.getMonthValue()];

                        v.setTextViewText(R.id.widget_days_badge, badge);
                        v.setTextViewText(R.id.widget_date, dateStr);
                        v.setTextViewText(R.id.widget_hours,
                                d1.format(heure) + " — " + e1.format(heure));

                        if (shifts.length() > 1) {
                            JSONObject s2 = shifts.getJSONObject(1);
                            LocalDateTime d2 = utcToLocal(s2.getString("from"), parse);
                            LocalDateTime e2 = utcToLocal(s2.getString("to"), parse);
                            v.setTextViewText(R.id.widget_next,
                                    d2.getDayOfMonth() + " " + MOIS[d2.getMonthValue()] +
                                            " · " + d2.format(heure) + " — " + e2.format(heure));
                        } else {
                            v.setTextViewText(R.id.widget_next, "—");
                        }
                    }
                } catch (Exception e) {
                    v.setTextViewText(R.id.widget_date, "Erreur");
                    v.setTextViewText(R.id.widget_hours, e.getMessage());
                    v.setTextViewText(R.id.widget_days_badge, "");
                    v.setTextViewText(R.id.widget_next, "");
                }

                mgr.updateAppWidget(widgetId, v);
            }
        });
    }
}