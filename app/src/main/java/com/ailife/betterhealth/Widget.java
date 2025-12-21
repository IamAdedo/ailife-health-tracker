package com.ailife.betterhealth;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.view.View;
import android.widget.RemoteViews;

import androidx.preference.PreferenceManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;

/**
 * Implementation of App Widget functionality.
 */
public class Widget extends AppWidgetProvider {

    static void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);

        int totalsteps = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDateTime startdate = LocalDateTime.of(LocalDateTime.now().getYear(), LocalDateTime.now().getMonth(),
                    LocalDateTime.now().getDayOfMonth(), 0, 0, 0);

            ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context,
                    (startdate.atZone(TimeZone.getDefault().toZoneId()).toEpochSecond()),
                    System.currentTimeMillis() / 1000L);

            for (JSONObject jsonobj : arraylist) {
                try {
                    totalsteps += jsonobj.getInt("steps");
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
            int hr = 0;
            int oxygen = 0;
            if (!arraylist.isEmpty()) {
                try {
                    hr = arraylist.get(arraylist.size() - 1).getInt("heartrate");
                    oxygen = arraylist.get(arraylist.size() - 1).getInt("bloodoxygen");
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
            // Construct the RemoteViews object
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
            views.setTextViewText(R.id.stepWidget, context.getString(R.string.widget_step) + totalsteps);
            views.setTextViewText(R.id.distanceWidget, context.getString(R.string.widget_distance)
                    + String.format("%.3f", BodyManager.getStepDistance(context, totalsteps)) + "km");
            views.setTextViewText(R.id.energyWidget, context.getString(R.string.widget_energy)
                    + String.format("%.2f", BodyManager.getStepCalories(context, totalsteps)) + "kcal");
            views.setTextViewText(R.id.heartWidget,
                    hr == 0 ? context.getString(R.string.waiting_data) : context.getString(R.string.widget_heart) + hr);
            views.setTextViewText(R.id.oxygenWidget, oxygen == 0 ? context.getString(R.string.waiting_data)
                    : context.getString(R.string.widget_oxygen) + oxygen);

            Set<String> show = sp.getStringSet("settingWidget",
                    new HashSet<>(Arrays.asList(context.getResources().getStringArray(R.array.widget_default))));
            views.setViewVisibility(R.id.stepWidget, show.contains("steps") ? View.VISIBLE : View.GONE);
            views.setViewVisibility(R.id.distanceWidget, show.contains("distance") ? View.VISIBLE : View.GONE);
            views.setViewVisibility(R.id.energyWidget, show.contains("energy") ? View.VISIBLE : View.GONE);
            views.setViewVisibility(R.id.heartWidget, show.contains("heart") ? View.VISIBLE : View.GONE);
            views.setViewVisibility(R.id.oxygenWidget, show.contains("oxygen") ? View.VISIBLE : View.GONE);

            int textsize = sp.getInt("settingWidgetTextSize", 20);
            views.setTextViewTextSize(R.id.stepWidget, android.util.TypedValue.COMPLEX_UNIT_SP, textsize);
            views.setTextViewTextSize(R.id.distanceWidget, android.util.TypedValue.COMPLEX_UNIT_SP, textsize);
            views.setTextViewTextSize(R.id.energyWidget, android.util.TypedValue.COMPLEX_UNIT_SP, textsize);
            views.setTextViewTextSize(R.id.heartWidget, android.util.TypedValue.COMPLEX_UNIT_SP, textsize);
            views.setTextViewTextSize(R.id.oxygenWidget, android.util.TypedValue.COMPLEX_UNIT_SP, textsize);

            // Instruct the widget manager to update the widget
            appWidgetManager.updateAppWidget(appWidgetId, views);
        }

    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        // There may be multiple widgets active, so update all of them
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onEnabled(Context context) {
        // Enter relevant functionality for when the first widget is created
    }

    @Override
    public void onDisabled(Context context) {
        // Enter relevant functionality for when the last widget is disabled
    }
}