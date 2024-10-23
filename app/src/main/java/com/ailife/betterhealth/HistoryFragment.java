package com.ailife.betterhealth;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class HistoryFragment extends Fragment {
    TextView textview;
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_history, container, false);
        ArrayList<JSONObject> arraylist = Logger.getInstance().readLog(getContext(), (System.currentTimeMillis() / 1000L)-86400,System.currentTimeMillis() / 1000L);
        textview = (TextView) rootView.findViewById(R.id.test);
        int totalsteps = 0;
        for (JSONObject jsonobj:
             arraylist) {
            try {
                totalsteps+=jsonobj.getInt("steps");
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        textview.setText(totalsteps+"");

        return rootView;
    }
}