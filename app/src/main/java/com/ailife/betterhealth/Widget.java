package com.ailife.betterhealth;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Build;
import android.widget.RemoteViews;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.TimeZone;

/**
 * Implementation of App Widget functionality.
 */
public class Widget extends AppWidgetProvider {

    static void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {


        int totalsteps = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDateTime startdate = LocalDateTime.of(LocalDateTime.now().getYear(), LocalDateTime.now().getMonth(), LocalDateTime.now().getDayOfMonth(), 0, 0, 0);

            ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(context, (startdate.atZone(TimeZone.getDefault().toZoneId()).toEpochSecond()), System.currentTimeMillis() / 1000L);

            for (JSONObject jsonobj : arraylist) {
                try {
                    totalsteps += jsonobj.getInt("steps");
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
            int hr = 0;
            int oxygen = 0;
            try {
                hr = arraylist.get(arraylist.size()-1).getInt("heartrate");
                oxygen = arraylist.get(arraylist.size()-1).getInt("bloodoxygen");
            } catch (JSONException e) {
                e.printStackTrace();
            }
            // Construct the RemoteViews object
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
            views.setTextViewText(R.id.stepWidget, context.getString(R.string.widget_step)+totalsteps);
            views.setTextViewText(R.id.heartWidget,  hr==0 ? context.getString(R.string.waiting_data) : context.getString(R.string.widget_heart)+hr);
            views.setTextViewText(R.id.oxygenWidget, oxygen==0 ? context.getString(R.string.waiting_data) : context.getString(R.string.widget_oxygen)+oxygen);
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