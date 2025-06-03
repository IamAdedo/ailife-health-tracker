package com.ailife.betterhealth;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import android.text.Layout;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.AxisBase;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

public class HistoryFragment extends Fragment {
    TextView totalstep;
    TextView heartrateavg;
    TextView oxygenavg;
    TextView summary;
    TextView nodata;
    TextView tvsleepTime;
    TextView tvawake;
    TextView tvrem;
    TextView tvlight;
    TextView tvdeep;
    TextView tvsleepUnavail;
    TextView tvStepGoal;

    View view;
    View sleepView;

    Button btype;
    Button btime;

    List<Entry> heartentries = new ArrayList<Entry>();
    List<Entry> stepentries = new ArrayList<Entry>();
    List<Entry> oxygenentries = new ArrayList<Entry>();
    LineChart hrchart;
    LineChart stepchart;
    LineChart oxygenchart;
    LineChart sleepchart;

    ArrayList<JSONObject> arraylist ;
    int totalsteps = 0;
    long i=0;
    long starttime = 0;
    long endtime = 0;
    long duration = 0;
    long hreccumulator = 0;
    long oxygencumulator = 0;
    int validhr=0;
    int validoxygen=0;
    int hrMax = 0;
    int hrMin = 0;
    int oxygenMax = 0;
    int oxygenMin = 0;


    int historymode = 0;
    int timemode = 24;
    long datemode;
    int datemodeyear;
    int datemodemonth;
    int datemodeday;
    long perfectStart;
    long perfectEnd;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_history, container, false);

        totalstep = (TextView) rootView.findViewById(R.id.stepsummerize);
        heartrateavg = (TextView) rootView.findViewById(R.id.hrsummerize);
        oxygenavg = (TextView) rootView.findViewById(R.id.oxygensummerize);
        summary = (TextView) rootView.findViewById(R.id.summerize);
        tvsleepTime = (TextView) rootView.findViewById(R.id.sleeptime);
        tvawake = (TextView) rootView.findViewById(R.id.tvAwake);
        tvrem = (TextView) rootView.findViewById(R.id.tvRem);
        tvlight = (TextView) rootView.findViewById(R.id.tvLight);
        tvdeep = (TextView) rootView.findViewById(R.id.tvDeep);
        tvsleepUnavail = (TextView) rootView.findViewById(R.id.sleep_unavailable);
        btype = (Button) rootView.findViewById(R.id.btn_history_type);
        btime = (Button) rootView.findViewById(R.id.btn_history_time);
        hrchart = (LineChart) rootView.findViewById(R.id.heartchart);
        stepchart = (LineChart) rootView.findViewById(R.id.stepchart);
        oxygenchart = (LineChart) rootView.findViewById(R.id.oxygenchart);
        sleepchart = (LineChart) rootView.findViewById(R.id.sleepchart);
        nodata = (TextView) rootView.findViewById(R.id.noData);
        view = (ScrollView) rootView.findViewById(R.id.scrollView);
        sleepView = (View) rootView.findViewById(R.id.sleepLayout);
        tvStepGoal = (TextView) rootView.findViewById(R.id.stepGoal);

        PopupMenu modeMenu = new PopupMenu(rootView.getContext(), btype);
        modeMenu.getMenuInflater().inflate(R.menu.history_mode_menu, modeMenu.getMenu());
        modeMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                int itemId = item.getItemId();
                if (itemId == R.id.menu_date) {
                    historymode = 0;
                } else if (itemId == R.id.menu_pass) {
                    historymode = 1;
                }
                updatePage();
                return true;
            }
        });
        PopupMenu timeMenu = new PopupMenu(rootView.getContext(),btype);
        timeMenu.getMenuInflater().inflate(R.menu.history_times_menu, timeMenu.getMenu());
        timeMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                int itemId = item.getItemId();
                if (itemId == R.id.menu_1h) {
                    timemode = 1;
                } else if (itemId == R.id.menu_2h) {
                    timemode = 2;
                } else if (itemId == R.id.menu_3h) {
                    timemode = 3;
                }else if (itemId == R.id.menu_4h) {
                    timemode = 4;
                }else if (itemId == R.id.menu_5h) {
                    timemode = 5;
                }else if (itemId == R.id.menu_6h) {
                    timemode = 6;
                }else if (itemId == R.id.menu_7h) {
                    timemode = 7;
                }else if (itemId == R.id.menu_8h) {
                    timemode = 8;
                }else if (itemId == R.id.menu_9h) {
                    timemode = 9;
                }else if (itemId == R.id.menu_10h) {
                    timemode = 10;
                } else if (itemId == R.id.menu_11h) {
                    timemode = 11;
                } else if (itemId == R.id.menu_12h) {
                    timemode = 12;
                }else if (itemId == R.id.menu_13h) {
                    timemode = 13;
                }else if (itemId == R.id.menu_14h) {
                    timemode = 14;
                }else if (itemId == R.id.menu_15h) {
                    timemode = 15;
                }else if (itemId == R.id.menu_16h) {
                    timemode = 16;
                }else if (itemId == R.id.menu_17h) {
                    timemode = 17;
                }else if (itemId == R.id.menu_18h) {
                    timemode = 18;
                }else if (itemId == R.id.menu_19h) {
                    timemode = 19;
                }else if (itemId == R.id.menu_20h) {
                    timemode = 20;
                }else if (itemId == R.id.menu_21h) {
                    timemode = 21;
                }else if (itemId == R.id.menu_22h) {
                    timemode = 22;
                }else if (itemId == R.id.menu_23h) {
                    timemode = 23;
                }else if (itemId == R.id.menu_24h) {
                    timemode = 24;
                }
                updatePage();
                return true;

            }
        });


        btime.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if(historymode==0) {
                    Calendar calender = Calendar.getInstance();
                    DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(), R.style.AppCompatDialog, new DatePickerDialog.OnDateSetListener() {
                        @Override
                        public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                            Calendar calendar2 = Calendar.getInstance();
                            calendar2.set(year, month, dayOfMonth, 0, 0, 0);
                            calendar2.set(Calendar.MILLISECOND, 0); // Ensure milliseconds are zero
                            datemode = calendar2.getTimeInMillis()/1000;
                            datemodeyear = year;
                            datemodemonth = month;
                            datemodeday = dayOfMonth;
                            updatePage();
                        }
                    }, calender.get(Calendar.YEAR),calender.get(Calendar.MONTH),calender.get(Calendar.DAY_OF_MONTH));
                    datePickerDialog.show();
                }else{
                    timeMenu.show();
                }
            }
        });
        btype.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                modeMenu.show();
            }
        });

        Calendar calendar = Calendar.getInstance();
        Calendar calendar2 = Calendar.getInstance();
        datemodeyear = calendar.get(Calendar.YEAR);
        datemodemonth = calendar.get(Calendar.MONTH);
        datemodeday = calendar.get(Calendar.DAY_OF_MONTH);
        calendar2.set(datemodeyear, datemodemonth, datemodeday, 0, 0, 0);
        calendar2.set(Calendar.MILLISECOND, 0); // Ensure milliseconds are zero
        datemode = calendar2.getTimeInMillis()/1000;

        updatePage();



        return rootView;
    }

    private void updatePage(){
        hrchart.clear();
        stepchart.clear();
        oxygenchart.clear();

        if(historymode==0) {
            btype.setText(getString(R.string.button_date));
            Calendar calender = Calendar.getInstance();
            if(datemodeyear==calender.get(Calendar.YEAR) && datemodemonth==calender.get(Calendar.MONTH) && datemodeday ==calender.get(Calendar.DAY_OF_MONTH)){
                btime.setText(getString(R.string.button_today));
                perfectStart = datemode;
                perfectEnd = System.currentTimeMillis() / 1000L;
                arraylist = Logger.getInstance().readLog(getContext(), perfectStart, perfectEnd);
            }else {
                btime.setText(datemodeyear + "/" + (datemodemonth + 1) + "/" + datemodeday);
                perfectStart = datemode;
                perfectEnd = datemode + 86400;
                arraylist = Logger.getInstance().readLog(getContext(), perfectStart, perfectEnd);
            }

        }else{
            btype.setText(getString(R.string.button_pass));
            btime.setText(timemode + getString(R.string.button_hour));
            perfectStart = (System.currentTimeMillis() / 1000L)-(3600L * timemode);
            perfectEnd = System.currentTimeMillis() / 1000L;
            arraylist = Logger.getInstance().readLog(getContext(), perfectStart, perfectEnd);
        }
        if(datemode>=System.currentTimeMillis() / 1000L){
            showWarning(getString(R.string.error_dialog_title), getString(R.string.error_future_date_selected));
            return;
        }
        if(readData()) {
            nodata.setVisibility(View.GONE);
            view.setVisibility(View.VISIBLE);
            calculatemisc();
            drawChart();
        }else{
            nodata.setVisibility(View.VISIBLE);
            view.setVisibility(View.GONE);
        }


        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getContext());
        if(sp.getBoolean("settingSleepDetect", false)){
            showSleepData();
        }

    }



    private boolean readData(){
        if(arraylist.isEmpty()){
            return false;
        }
        try {
            JSONObject jsonobjstart = new JSONObject();
            jsonobjstart.put("unix", perfectStart);
            jsonobjstart.put("steps", 0);
            jsonobjstart.put("heartrate", 0);
            jsonobjstart.put("bloodoxygen", 0);
            arraylist.add(0, jsonobjstart);
            JSONObject jsonobjend = new JSONObject();
            jsonobjend.put("unix", perfectEnd);
            jsonobjend.put("steps", 0);
            jsonobjend.put("heartrate", 0);
            jsonobjend.put("bloodoxygen", 0);
            arraylist.add(jsonobjend);
            starttime = arraylist.get(0).getLong("unix");
            endtime = arraylist.get(arraylist.size()-1).getLong("unix");
        } catch (JSONException e) {
            e.printStackTrace();
            return false;
        }
        duration = endtime-starttime;
        totalsteps = 0;
        hreccumulator = 0;
        oxygencumulator = 0;
        validhr = 0;
        validoxygen = 0;
        hrMax = 0;
        hrMin = 200;
        oxygenMax = 0;
        oxygenMin = 100;

        heartentries = new ArrayList<Entry>();
        oxygenentries = new ArrayList<Entry>();
        stepentries = new ArrayList<Entry>();
        for (int i=0;i<arraylist.size();i++ ) {
            JSONObject jsonobj = arraylist.get(i);
            try {
                long t = ((jsonobj.getLong("unix")-starttime));
                totalsteps+=jsonobj.getInt("steps");
                if(jsonobj.getInt("heartrate")!=0) {
                    if(jsonobj.getInt("heartrate")>hrMax){
                        hrMax = jsonobj.getInt("heartrate");
                    }
                    if(jsonobj.getInt("heartrate")<hrMin){
                        hrMin = jsonobj.getInt("heartrate");
                    }
                    hreccumulator += jsonobj.getInt("heartrate");
                    validhr++;
                }
                if(jsonobj.getInt("bloodoxygen")!=0) {
                    if(jsonobj.getInt("bloodoxygen")>oxygenMax){
                        oxygenMax = jsonobj.getInt("bloodoxygen");
                    }
                    if(jsonobj.getInt("bloodoxygen")<oxygenMin){
                        oxygenMin = jsonobj.getInt("bloodoxygen");
                    }
                    oxygencumulator += jsonobj.getInt("bloodoxygen");
                    validoxygen++;
                }
                heartentries.add(new Entry(t, jsonobj.getInt("heartrate")));
                oxygenentries.add(new Entry(t, jsonobj.getInt("bloodoxygen")));
                stepentries.add(new Entry(t, totalsteps));
                if(i>0) {
                    SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getContext());
                    int t2 = Integer.parseInt(sp.getString("settingLogInterval", "15"))* 60;
                    JSONObject prevobj = arraylist.get(i - 1);
                    if (jsonobj.getLong("unix") - prevobj.getLong("unix") > 2*t2) {
                        heartentries.add(heartentries.size() - 1, new Entry(prevobj.getLong("unix")+1-starttime, 0));
                        oxygenentries.add(oxygenentries.size() - 1, new Entry(prevobj.getLong("unix")+1-starttime, 0));
                        heartentries.add(heartentries.size() - 1, new Entry(jsonobj.getLong("unix")-1-starttime, 0));
                        oxygenentries.add(oxygenentries.size() - 1, new Entry(jsonobj.getLong("unix")-1-starttime, 0));
                    }

                }

            } catch (JSONException e) {
                e.printStackTrace();
                Toast.makeText(getContext(), "exception", Toast.LENGTH_SHORT).show();
                return false;
            }
        }
        return true;
    }

    private void calculatemisc(){
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getContext());

        double distance = BodyManager.getStepDistance(getContext(), totalsteps);
        double energy = BodyManager.getStepCalories(getContext(), totalsteps);

        StringBuilder sb = new StringBuilder();
        //sb.append(getString(R.string.total));
        //sb.append(" ");
        sb.append(totalsteps);
        sb.append(" ");
        sb.append(getString(R.string.total_step));
        sb.append(", ");
        sb.append(String.format("%.3f", distance));
        sb.append(" ");
        sb.append(getString(R.string.total_distance));
        sb.append(", ");
        sb.append(String.format("%.2f", energy));
        sb.append(" ");
        sb.append(getString(R.string.total_energy));

        totalstep.setText(sb.toString());

        if(historymode==0){
            tvStepGoal.setVisibility(View.VISIBLE);
            sb = new StringBuilder();
            sb.append(getString(R.string.step_goal_1));
            sb.append(" ");
            sb.append((int)(100*totalsteps/Integer.parseInt(sp.getString("settingStepTarget", "10000" +
                    "" +
                    "" +
                    "" +
                    "" +
                    "" +
                    ""))));
            sb.append(getString(R.string.step_goal_2));
            tvStepGoal.setText(sb.toString());
        }else{
            tvStepGoal.setVisibility(View.GONE);
        }



        sb = new StringBuilder();

        sb.append(getString(R.string.data_entries));
        sb.append(" ");
        sb.append(arraylist.size());
        sb.append(", ");
        sb.append(getString(R.string.valid_heart_rate));
        sb.append(" ");
        sb.append(validhr);
        sb.append(", ");
        sb.append(getString(R.string.valid_blood_oxygen));
        sb.append(" ");
        sb.append(validoxygen);

        summary.setText(sb.toString());

        if(validhr>0) {
            hreccumulator = hreccumulator / validhr;
            sb = new StringBuilder();
            sb.append(getString(R.string.average));
            sb.append(" ");
            sb.append(hreccumulator);
            if(hrMax>hrMin){
                sb.append(", ");
                sb.append(getString(R.string.Max));
                sb.append(" ");
                sb.append(hrMax);
                sb.append(", ");
                sb.append(getString(R.string.Min));
                sb.append(" ");
                sb.append(hrMin);
            }
            heartrateavg.setText(sb.toString());
        }
        if(validoxygen>0) {
            oxygencumulator = oxygencumulator / validoxygen;
            sb = new StringBuilder();
            sb.append(getString(R.string.average));
            sb.append(" ");
            sb.append(oxygencumulator);
            if(oxygenMax>oxygenMin){
                sb.append(", ");
                sb.append(getString(R.string.Max));
                sb.append(" ");
                sb.append(oxygenMax);
                sb.append(", ");
                sb.append(getString(R.string.Min));
                sb.append(" ");
                sb.append(oxygenMin);
            }
            oxygenavg.setText(sb.toString());
        }

    }

    private void drawChart(){

        LineDataSet hrdataSet = new LineDataSet(heartentries, ""); // add heartentries to dataset
        hrchart.getDescription().setEnabled(false);
        hrchart.setDragEnabled(false);
        hrchart.setScaleEnabled(false);
        hrchart.setPinchZoom(false);
        hrchart.setDrawGridBackground(false);
        hrdataSet.setMode(LineDataSet.Mode.LINEAR);
        hrdataSet.setCubicIntensity(0.2f);
        hrdataSet.setDrawFilled(true);
        hrdataSet.setDrawCircles(false);
        hrdataSet.setFillAlpha(255);
        hrdataSet.setFillColor(Color.rgb(255, 0, 0));
        hrdataSet.setColor(Color.rgb(255, 0, 0));
        hrdataSet.setValueTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        hrdataSet.setValueTextSize(0);
        LineData lineData = new LineData(hrdataSet);
        hrchart.setData(lineData);
        Legend l = hrchart.getLegend();
        l.setEnabled(false);

        YAxis leftAxis = hrchart.getAxisLeft();
        leftAxis.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART);
        leftAxis.setTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        leftAxis.setDrawGridLines(true);
        leftAxis.setGranularityEnabled(true);
        leftAxis.setAxisMinimum(40f);

        YAxis rightAxis = hrchart.getAxisRight();
        rightAxis.setEnabled(false);

        XAxis xaxis = hrchart.getXAxis();
        xaxis.setEnabled(true);
        xaxis.setTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        xaxis.setValueFormatter(new ValueFormatter() {

            private final SimpleDateFormat mFormat = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
            @Override
            public String getFormattedValue(float value) {

                return mFormat.format(new Date((long)(starttime+value)*1000L));
            }
        });


        hrchart.invalidate();


        LineDataSet oxygendataSet = new LineDataSet(oxygenentries, ""); // add heartentries to dataset
        oxygenchart.getDescription().setEnabled(false);
        oxygenchart.setTouchEnabled(false);
        oxygenchart.setDragEnabled(false);
        oxygenchart.setScaleEnabled(false);
        oxygenchart.setPinchZoom(false);
        oxygenchart.setDrawGridBackground(false);
        oxygenchart.setMaxHighlightDistance(300);
        oxygendataSet.setMode(LineDataSet.Mode.LINEAR);
        oxygendataSet.setCubicIntensity(0.2f);
        oxygendataSet.setDrawFilled(true);
        oxygendataSet.setDrawCircles(false);
        oxygendataSet.setFillAlpha(255);
        oxygendataSet.setFillColor(Color.rgb(0, 0, 255));
        oxygendataSet.setColor(Color.rgb(0, 0, 255));
        oxygendataSet.setValueTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        oxygendataSet.setValueTextSize(0);
        LineData oxygenlineData = new LineData(oxygendataSet);
        oxygenchart.setData(oxygenlineData);
        Legend l2 = oxygenchart.getLegend();
        l2.setEnabled(false);
        YAxis leftAxis2 = oxygenchart.getAxisLeft();
        leftAxis2.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART);
        leftAxis2.setTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        leftAxis2.setDrawGridLines(true);
        leftAxis2.setGranularityEnabled(true);
        leftAxis2.setAxisMinimum(80f);

        YAxis rightAxis2 = oxygenchart.getAxisRight();
        rightAxis2.setEnabled(false);

        XAxis xaxis2 = oxygenchart.getXAxis();
        xaxis2.setEnabled(true);
        xaxis2.setTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        xaxis2.setValueFormatter(new ValueFormatter() {

            private final SimpleDateFormat mFormat = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
            @Override
            public String getFormattedValue(float value) {

                return mFormat.format(new Date((long)(starttime+value)*1000L));
            }
        });
        oxygenchart.invalidate();


        LineDataSet stepdataset = new LineDataSet(stepentries, ""); // add heartentries to dataset
        stepchart.getDescription().setEnabled(false);
        stepchart.setTouchEnabled(false);
        stepchart.setDragEnabled(false);
        stepchart.setScaleEnabled(false);
        stepchart.setPinchZoom(false);
        stepchart.setDrawGridBackground(false);
        stepchart.setMaxHighlightDistance(300);
        stepdataset.setMode(LineDataSet.Mode.LINEAR);
        stepdataset .setCubicIntensity(0.2f);
        stepdataset.setDrawFilled(true);
        stepdataset.setDrawCircles(false);
        stepdataset.setFillAlpha(255);
        stepdataset.setFillColor(Color.rgb(0, 255, 0));
        stepdataset.setColor(Color.rgb(0, 255, 0));
        stepdataset.setValueTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        stepdataset.setValueTextSize(0);
        LineData steplinedata = new LineData(stepdataset);
        stepchart.setData(steplinedata);
        Legend l3 = stepchart.getLegend();
        l3.setEnabled(false);
        YAxis leftAxis3 = stepchart.getAxisLeft();
        leftAxis3.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART);
        leftAxis3.setTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        leftAxis3.setDrawGridLines(true);
        leftAxis3.setGranularityEnabled(true);
        leftAxis3.setAxisMinimum(0f);

        YAxis rightAxis3 = stepchart.getAxisRight();
        rightAxis3.setEnabled(false);

        XAxis xaxis3 = stepchart.getXAxis();
        xaxis3.setEnabled(true);
        xaxis3.setTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        xaxis3.setValueFormatter(new ValueFormatter() {

            private final SimpleDateFormat mFormat = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
            @Override
            public String getFormattedValue(float value) {

                return mFormat.format(new Date((long)(starttime+value)*1000L));
            }
        });
        stepchart.invalidate();
    }

    private void showSleepData() {
        if (historymode == 1) {
            tvsleepUnavail.setVisibility(View.VISIBLE);
            tvsleepUnavail.setText(getString(R.string.sleep_wrong_mode));
            sleepView.setVisibility(View.GONE);
            return;
        }
        boolean dataAvailable = true;

        ArrayList<JSONObject> sleepArray = new ArrayList<>();
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getContext());
        String dayStart = sp.getString("settingDayStart", "15:00");
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalTime localTime = LocalTime.parse(dayStart, DateTimeFormatter.ofPattern("HH:mm"));
            int hour = localTime.get(ChronoField.CLOCK_HOUR_OF_DAY);
            int minute = localTime.get(ChronoField.MINUTE_OF_HOUR);
            Calendar calendar = Calendar.getInstance();
            calendar.set(datemodeyear, datemodemonth, datemodeday, hour, minute, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            long sleepStop = calendar.getTimeInMillis()/1000;
            long sleepStart = sleepStop - 86400;
            sleepArray = Logger.getInstance().readLog(getContext(), sleepStart, sleepStop);
        }

        SleepProcessor sleepProcessor = null;
        if (sleepArray.isEmpty()) {
            dataAvailable = false;
        } else {
            sleepProcessor = new SleepProcessor(getContext(), sleepArray);
            try {
                if (!sleepProcessor.findSleepTime()) {
                    dataAvailable = false;
                }else {
                    sleepProcessor.doClassification();
                }
            } catch (JSONException e) {
                e.printStackTrace();
                dataAvailable = false;
            }
        }
        if (!dataAvailable) {
            tvsleepUnavail.setVisibility(View.VISIBLE);
            tvsleepUnavail.setText(getString(R.string.sleep_data_unavailable));
            sleepView.setVisibility(View.GONE);
            return;
        }
        tvsleepUnavail.setVisibility(View.GONE);
        sleepView.setVisibility(View.VISIBLE);


        SimpleDateFormat format = new SimpleDateFormat("MM/dd HH:mm", Locale.ENGLISH);
        long sleepTime = sleepProcessor.getSleepTime() * 1000L;
        long wakeTime = sleepProcessor.getWakeTime() * 1000L;
        long duration = (wakeTime - sleepTime) / 60000L;
        StringBuilder str = new StringBuilder();
        str.append(format.format(new Date(sleepTime)));
        str.append(" ~ ");
        str.append(format.format(new Date(wakeTime)));
        str.append(" (");
        str.append(duration / 60);
        str.append("H");
        str.append(duration % 60);
        str.append("m)");
        tvsleepTime.setText(str.toString());
        StringBuilder str2 = new StringBuilder();
        int awakemin = (int) (sleepProcessor.getAwakeTime() / 60);
        str2.append(getText(R.string.awake));
        str2.append(":  ");
        str2.append(awakemin / 60);
        str2.append("H");
        str2.append(awakemin % 60);
        str2.append("m");
        tvawake.setText(str2.toString());
        StringBuilder str3 = new StringBuilder();
        int remmin = (int) (sleepProcessor.getRemTime() / 60);
        str3.append(getText(R.string.rem));
        str3.append(":  ");
        str3.append(remmin / 60);
        str3.append("H");
        str3.append(remmin % 60);
        str3.append("m");
        tvrem.setText(str3.toString());
        StringBuilder str4 = new StringBuilder();
        int lightmin = (int) (sleepProcessor.getLightTime() / 60);
        str4.append(getText(R.string.light_sleep));
        str4.append(":  ");
        str4.append(lightmin / 60);
        str4.append("H");
        str4.append(lightmin % 60);
        str4.append("m");
        tvlight.setText(str4.toString());
        StringBuilder str5 = new StringBuilder();
        int deepmin = (int) (sleepProcessor.getDeepTime() / 60);
        str5.append(getText(R.string.deep_sleep));
        str5.append(":  ");
        str5.append(deepmin / 60);
        str5.append("H");
        str5.append(deepmin % 60);
        str5.append("m");
        tvdeep.setText(str5.toString());


        ArrayList<JSONObject> processedList = sleepProcessor.getResult();

        ArrayList<Entry> awakeEntry = new ArrayList<>();
        ArrayList<Entry> remEntry = new ArrayList<>();
        ArrayList<Entry> lightEntry = new ArrayList<>();
        ArrayList<Entry> deepEntry = new ArrayList<>();
        long startTime = 0;
        try {
            startTime = processedList.get(0).getLong("unix");
            for (int i = 1; i < processedList.size() - 1; i++) {
                JSONObject object = processedList.get(i);
                long t = object.getLong("unix") - startTime;
                long tprev = object.getLong("unix") - ((object.getLong("unix") - processedList.get(i - 1).getLong("unix")) / 2) - startTime;
                long tnext = object.getLong("unix") - ((object.getLong("unix") - processedList.get(i + 1).getLong("unix")) / 2) - startTime;
                awakeEntry.add(new Entry(tprev, object.getInt("class") == SleepProcessor.AWAKE ? 10 : 0));
                remEntry.add(new Entry(tprev, object.getInt("class") == SleepProcessor.REM_SLEEP ? 10 : 0));
                lightEntry.add(new Entry(tprev, object.getInt("class") == SleepProcessor.LIGHT_SLEEP ? 10 : 0));
                deepEntry.add(new Entry(tprev, object.getInt("class") == SleepProcessor.DEEP_SLEEP ? 10 : 0));
                awakeEntry.add(new Entry(t, object.getInt("class") == SleepProcessor.AWAKE ? 10 : 0));
                remEntry.add(new Entry(t, object.getInt("class") == SleepProcessor.REM_SLEEP ? 10 : 0));
                lightEntry.add(new Entry(t, object.getInt("class") == SleepProcessor.LIGHT_SLEEP ? 10 : 0));
                deepEntry.add(new Entry(t, object.getInt("class") == SleepProcessor.DEEP_SLEEP ? 10 : 0));
                awakeEntry.add(new Entry(tnext, object.getInt("class") == SleepProcessor.AWAKE ? 10 : 0));
                remEntry.add(new Entry(tnext, object.getInt("class") == SleepProcessor.REM_SLEEP ? 10 : 0));
                lightEntry.add(new Entry(tnext, object.getInt("class") == SleepProcessor.LIGHT_SLEEP ? 10 : 0));
                deepEntry.add(new Entry(tnext, object.getInt("class") == SleepProcessor.DEEP_SLEEP ? 10 : 0));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }

        sleepchart.getDescription().setEnabled(false);
        sleepchart.setTouchEnabled(false);
        sleepchart.setDragEnabled(false);
        sleepchart.setScaleEnabled(false);
        sleepchart.setPinchZoom(false);
        sleepchart.setDrawGridBackground(false);
        sleepchart.setMaxHighlightDistance(300);
        LineDataSet awake = new LineDataSet(awakeEntry, getString(R.string.awake));
        awake.setMode(LineDataSet.Mode.LINEAR);
        awake.setDrawFilled(true);
        awake.setDrawCircles(false);
        awake.setFillAlpha(255);
        awake.setLineWidth(0f);
        awake.setFillColor(Color.rgb(255, 230, 0));
        awake.setColor(Color.rgb(255, 230, 0));

        LineDataSet rem = new LineDataSet(remEntry, getString(R.string.rem));
        rem.setMode(LineDataSet.Mode.LINEAR);
        rem.setDrawFilled(true);
        rem.setDrawCircles(false);
        rem.setFillAlpha(255);
        awake.setLineWidth(0f);
        rem.setFillColor(Color.rgb(0, 200, 0));
        rem.setColor(Color.rgb(0, 200, 0));

        LineDataSet light = new LineDataSet(lightEntry, getString(R.string.light_sleep));
        light.setMode(LineDataSet.Mode.LINEAR);
        light.setDrawFilled(true);
        light.setDrawCircles(false);
        light.setFillAlpha(255);
        awake.setLineWidth(0f);
        light.setFillColor(Color.rgb(0, 230, 255));
        light.setColor(Color.rgb(0, 230, 255));

        LineDataSet deep = new LineDataSet(deepEntry, getString(R.string.deep_sleep));
        deep.setMode(LineDataSet.Mode.LINEAR);
        deep.setDrawFilled(true);
        deep.setDrawCircles(false);
        deep.setFillAlpha(255);
        awake.setLineWidth(0f);
        deep.setFillColor(Color.rgb(128, 0, 255));
        deep.setColor(Color.rgb(128, 0, 255));

        LineData lineData = new LineData(deep, light, rem, awake);
        sleepchart.setData(lineData);
        sleepchart.getAxisLeft().setEnabled(false);
        sleepchart.getAxisRight().setEnabled(false);
        sleepchart.getLegend().setTextColor(ContextCompat.getColor(getContext(), R.color.colorText));

        XAxis xaxis4 = sleepchart.getXAxis();
        xaxis4.setEnabled(true);
        xaxis4.setTextColor(ContextCompat.getColor(getContext(), R.color.colorText));
        long finalStartTime = startTime;
        xaxis4.setValueFormatter(new ValueFormatter() {

            private final SimpleDateFormat mFormat = new SimpleDateFormat("HH:mm", Locale.ENGLISH);

            @Override
            public String getFormattedValue(float value) {

                return mFormat.format(new Date((long) (finalStartTime + value) * 1000L));
            }
        });
        sleepchart.invalidate();

    }

    private void showWarning(String title, String message){
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle(title)
                .setMessage(message)
                .setCancelable(true)
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                    }
                }).show();


    }


}