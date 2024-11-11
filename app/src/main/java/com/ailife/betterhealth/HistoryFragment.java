package com.ailife.betterhealth;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

public class HistoryFragment extends Fragment {
    TextView totalstep;
    TextView heartrateavg;
    TextView oxygenavg;
    TextView summary;

    List<Entry> heartentries = new ArrayList<Entry>();
    List<Entry> stepentries = new ArrayList<Entry>();
    List<Entry> oxygenentries = new ArrayList<Entry>();
    LineChart hrchart;
    LineChart stepchart;
    LineChart oxygenchart;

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
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_history, container, false);

        totalstep = (TextView) rootView.findViewById(R.id.stepsummerize);
        heartrateavg = (TextView) rootView.findViewById(R.id.hrsummerize);
        oxygenavg = (TextView) rootView.findViewById(R.id.oxygensummerize);
        summary = (TextView) rootView.findViewById(R.id.summerize);
        hrchart = (LineChart) rootView.findViewById(R.id.heartchart);
        stepchart = (LineChart) rootView.findViewById(R.id.stepchart);
        oxygenchart = (LineChart) rootView.findViewById(R.id.oxygenchart);
        arraylist = Logger.getInstance().readLog(getContext(), (System.currentTimeMillis() / 1000L)-86400,System.currentTimeMillis() / 1000L);

        if(readData()) {
            calculatemisc();
            drawChart();
        }

        return rootView;
    }

    private boolean readData(){
        if(arraylist.isEmpty()){
            return false;
        }
        try {
            starttime = arraylist.get(0).getLong("unix");
            endtime = arraylist.get(arraylist.size()-1).getLong("unix");
        } catch (JSONException e) {
            e.printStackTrace();
            return false;
        }
        duration = endtime-starttime;
        for (int i=0;i<arraylist.size();i++ ) {
            JSONObject jsonobj = arraylist.get(i);
            try {
                long t = ((jsonobj.getLong("unix")-starttime));
                totalsteps+=jsonobj.getInt("steps");
                if(jsonobj.getInt("heartrate")!=0) {
                    hreccumulator += jsonobj.getInt("heartrate");
                    validhr++;
                }
                if(jsonobj.getInt("bloodoxygen")!=0) {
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
                        heartentries.add(heartentries.size() - 2, new Entry(prevobj.getLong("unix")+1-starttime, 0));
                        //oxygenentries.add(oxygenentries.size() - 2, new Entry(prevobj.getLong("unix")+1-starttime, 0));
                        //heartentries.add(heartentries.size() - 2, new Entry(jsonobj.getLong("unix")-1-starttime, 0));
                        //oxygenentries.add(oxygenentries.size() - 2, new Entry(jsonobj.getLong("unix")-1-starttime, 0));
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
        if(validhr>0&&validoxygen>0) {
            hreccumulator = hreccumulator / validhr;
            oxygencumulator = oxygencumulator / validoxygen;

            totalstep.setText(getString(R.string.total_step) + " " + totalsteps);
            heartrateavg.setText(getString(R.string.average_heartrate) + " " + hreccumulator);
            oxygenavg.setText(getString(R.string.average_bloodoxygen) + " " + oxygencumulator);
            summary.setText("data entries: " + arraylist.size() + ", valid heart rates: " + validhr + ", valid blood oxygen: " + validoxygen);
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
        LineData lineData = new LineData(hrdataSet);
        hrchart.setData(lineData);
        Legend l = hrchart.getLegend();
        l.setEnabled(false);

        YAxis leftAxis = hrchart.getAxisLeft();
        leftAxis.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART);
        leftAxis.setTextColor(Color.BLACK);
        leftAxis.setDrawGridLines(true);
        leftAxis.setGranularityEnabled(true);
        leftAxis.setAxisMinimum(0f);

        YAxis rightAxis = hrchart.getAxisRight();
        rightAxis.setEnabled(false);

        XAxis xaxis = hrchart.getXAxis();
        xaxis.setEnabled(false);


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
        LineData oxygenlineData = new LineData(oxygendataSet);
        oxygenchart.setData(oxygenlineData);
        Legend l2 = oxygenchart.getLegend();
        l2.setEnabled(false);
        YAxis leftAxis2 = oxygenchart.getAxisLeft();
        leftAxis2.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART);
        leftAxis2.setTextColor(Color.BLACK);
        leftAxis2.setDrawGridLines(true);
        leftAxis2.setGranularityEnabled(true);
        leftAxis2.setAxisMinimum(0f);

        YAxis rightAxis2 = oxygenchart.getAxisRight();
        rightAxis2.setEnabled(false);

        XAxis xaxis2 = oxygenchart.getXAxis();
        xaxis2.setEnabled(false);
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
        LineData steplinedata = new LineData(stepdataset);
        stepchart.setData(steplinedata);
        Legend l3 = stepchart.getLegend();
        l3.setEnabled(false);
        YAxis leftAxis3 = stepchart.getAxisLeft();
        leftAxis3.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART);
        leftAxis3.setTextColor(Color.BLACK);
        leftAxis3.setDrawGridLines(true);
        leftAxis3.setGranularityEnabled(true);
        leftAxis3.setAxisMinimum(0f);

        YAxis rightAxis3 = stepchart.getAxisRight();
        rightAxis3.setEnabled(false);

        XAxis xaxis3 = stepchart.getXAxis();
        xaxis3.setEnabled(false);
        stepchart.invalidate();
    }




}