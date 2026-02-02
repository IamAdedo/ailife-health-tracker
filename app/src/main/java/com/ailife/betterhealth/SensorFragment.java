package com.ailife.betterhealth;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.smart.cc.stepcounter.PEDOMETERALG;

import java.text.SimpleDateFormat;
import java.util.Date;

public class SensorFragment extends Fragment {
    Button btnStep;
    Button btnHeart;
    Button btnOxygen;
    Button btnPressure;
    TextView tvStep;
    TextView tvHeart;
    TextView tvOxygen;
    TextView tvPressure;
    TextView tvStepSub;
    TextView tvHeartSub;
    TextView tvOxygenSub;
    TextView tvPressureSub;
    View layoutOxygen;
    View layoutPressure;

    Handler handler;
    Runnable runnable;
    Runnable stepRunnable;

    TextView updateMain;
    TextView updateSub;

    heartCallBack callBack;

    int animation = 0;
    int animateFrame = 0;

    int currentHeartRate = 0;
    int currentOxygen = 0;

    HWlayer hwlayer;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        hwlayer = HWlayer.getInstance(getContext());
        handler = new Handler();
        runnable = new Runnable() {
            @Override
            public void run() {
                handler.removeCallbacks(runnable);
                StringBuilder sb = new StringBuilder();
                sb.append(getString(R.string.text_measuring));
                for (int i = 0; i < animateFrame; i++) {
                    sb.append(".");
                }
                animateFrame++;
                if (animateFrame > 5) {
                    animateFrame = 0;
                }
                updateSub.setText(sb.toString());

                handler.postDelayed(runnable, 100L);
            }
        };

        callBack = new heartCallBack() {
            @Override
            public void onError() {
                updateMain.setText(getString(R.string.text_error));
            }

            @Override
            public void onWait() {
                updateMain.setText(getString(R.string.text_waiting));
            }

            @Override
            public void onInstaVal(int i, int j) {
                if (j == 0) {
                    updateMain.setText(String.valueOf(i));
                } else {
                    updateMain.setText(i + "/" + j);
                }
            }

            @Override
            public void onStableVal(int i, int j) {
                if (updateMain == tvHeart) {
                    currentHeartRate = i;
                } else if (updateMain == tvOxygen) {
                    currentOxygen = i;
                }

                if (j == 0) {
                    updateMain.setText(String.valueOf(i));
                } else {
                    updateMain.setText(i + "/" + j);
                }
            }

            @Override
            public void onStop() {
                if (currentHeartRate != 0 || currentOxygen != 0) {
                    Logger.getInstance(getContext()).Log(getContext(), 0, currentHeartRate, currentOxygen);
                    Toast.makeText(getContext(), "Result saved to log", Toast.LENGTH_SHORT).show();
                    currentHeartRate = 0;
                    currentOxygen = 0;
                }

                handler.removeCallbacks(runnable);
                updateSub.setText(getString(R.string.text_measured_at) + " " + getString(R.string.text_measured_now));
                btnHeart.setText(getString(R.string.btn_refresh));
                btnOxygen.setText(getString(R.string.btn_refresh));
                btnPressure.setText(getString(R.string.btn_refresh));
            }

            @Override
            public void onGiveUp() {
                updateMain.setText(getString(R.string.text_measure_failed));
            }
        };

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_sensor, container, false);
        // Inflate the layout for this fragment
        btnStep = rootView.findViewById(R.id.btnStep);
        btnHeart = rootView.findViewById(R.id.btnHeart);
        btnOxygen = rootView.findViewById(R.id.btnOxygen);
        btnPressure = rootView.findViewById(R.id.btnPressure);
        tvStep = rootView.findViewById(R.id.tvStep);
        tvHeart = rootView.findViewById(R.id.tvHeart);
        tvOxygen = rootView.findViewById(R.id.tvOxygen);
        tvPressure = rootView.findViewById(R.id.tvPressure);
        tvStepSub = rootView.findViewById(R.id.tvStepSub);
        tvHeartSub = rootView.findViewById(R.id.tvHeartSub);
        tvOxygenSub = rootView.findViewById(R.id.tvOxygenSub);
        tvPressureSub = rootView.findViewById(R.id.tvPressureSub);

        layoutOxygen = rootView.findViewById(R.id.layoutOxygen);
        layoutPressure = rootView.findViewById(R.id.layoutPressure);

        if (!hwlayer.checkOxygen()) {
            layoutOxygen.setVisibility(View.GONE);
        }
        if (!hwlayer.checkPressure()) {
            layoutPressure.setVisibility(View.GONE);
        }

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getContext());

        initButton();

        return rootView;
    }

    @Override
    public void onResume() {
        super.onResume();
        preloadData();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (handler != null && stepRunnable != null) {
            handler.removeCallbacks(stepRunnable);
        }
        hwlayer.stop();
    }

    private void preloadData() {
        tvPressure.setText(getString(R.string.text_waiting));
        tvPressureSub.setText(getString(R.string.text_waiting));

        new Thread(new Runnable() {
            @Override
            public void run() {
                final Context context = getContext();
                if (context == null)
                    return;

                final int steps = HistoryUtil.readTodayStep(context);
                final int lastHeart = HistoryUtil.readLastHeart(context);
                final long lastHeartTime = HistoryUtil.readLastHeartTime(context);
                final int lastOxygen = HistoryUtil.readLastOxygen(context);
                final long lastOxygenTime = HistoryUtil.readLastOxygenTime(context);

                if (getActivity() != null) {
                    getActivity().runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!isAdded() || getContext() == null)
                                return;

                            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
                            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);

                            if (sp.getBoolean("settingBackgroundEnabled", false)) {
                                tvStep.setText(String.valueOf(steps));
                            } else {
                                tvStep.setText(getString(R.string.logger_disabled));
                            }

                            if (lastHeart != 0) {
                                tvHeart.setText(String.valueOf(lastHeart));
                                tvHeartSub.setText(getString(R.string.text_measured_at) + " "
                                        + sdf.format(new Date(lastHeartTime * 1000)));
                            } else {
                                tvHeart.setText(getString(R.string.text_waiting));
                                tvHeartSub.setText(getString(R.string.text_waiting));
                            }

                            if (lastOxygen != 0) {
                                tvOxygen.setText(String.valueOf(lastOxygen));
                                tvOxygenSub.setText(getString(R.string.text_measured_at) + " "
                                        + sdf.format(new Date(lastOxygenTime * 1000)));
                            } else {
                                tvOxygen.setText(getString(R.string.text_waiting));
                                tvOxygenSub.setText(getString(R.string.text_waiting));
                            }
                        }
                    });
                }
            }
        }).start();

        // Delay step sensor reading to allow sensor callback to fire first
        stepRunnable = new Runnable() {
            @Override
            public void run() {
                if (isAdded() && getContext() != null && tvStepSub != null) {
                    tvStepSub.setText(getString(R.string.text_raw_step) + " " + hwlayer.steps());
                }
            }
        };
        handler.postDelayed(stepRunnable, 300);

    }

    private void initButton() {
        btnStep.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tvStepSub.setText(getString(R.string.text_raw_step) + " " + hwlayer.steps());
            }
        });
        btnHeart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!btnHeart.getText().equals(getString(R.string.btn_refresh))) {
                    hwlayer.stop();
                    btnHeart.setText(getString(R.string.btn_refresh));
                } else if (hwlayer.isBusy()) {
                    Toast.makeText(getContext(), getString(R.string.sensor_busy), Toast.LENGTH_SHORT).show();
                } else {
                    updateMain = tvHeart;
                    updateSub = tvHeartSub;
                    currentHeartRate = 0;
                    currentOxygen = 0;
                    if (hwlayer.heartrate(callBack)) {
                        btnHeart.setText(getString(R.string.btn_stop));
                        runnable.run();
                    } else {
                        Toast.makeText(getContext(), getString(R.string.sensor_not_support), Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
        btnOxygen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!btnOxygen.getText().equals(getString(R.string.btn_refresh))) {
                    hwlayer.stop();
                    btnOxygen.setText(getString(R.string.btn_refresh));
                } else if (hwlayer.isBusy()) {
                    Toast.makeText(getContext(), getString(R.string.sensor_busy), Toast.LENGTH_SHORT).show();
                } else {
                    updateMain = tvOxygen;
                    updateSub = tvOxygenSub;
                    currentHeartRate = 0;
                    currentOxygen = 0;
                    if (hwlayer.bloodoxygen(callBack)) {
                        btnOxygen.setText(getString(R.string.btn_stop));
                        runnable.run();
                    } else {
                        Toast.makeText(getContext(), getString(R.string.sensor_not_support), Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
        btnPressure.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!btnPressure.getText().equals(getString(R.string.btn_refresh))) {
                    hwlayer.stop();
                    btnPressure.setText(getString(R.string.btn_refresh));
                } else if (hwlayer.isBusy()) {
                    Toast.makeText(getContext(), getString(R.string.sensor_busy), Toast.LENGTH_SHORT).show();
                } else {
                    updateMain = tvPressure;
                    updateSub = tvPressureSub;
                    if (hwlayer.bloodpressure(callBack)) {
                        btnPressure.setText(getString(R.string.btn_stop));
                        runnable.run();
                    } else {
                        Toast.makeText(getContext(), getString(R.string.sensor_not_support), Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(runnable);

    }
}