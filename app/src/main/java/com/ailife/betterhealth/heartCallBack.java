package com.ailife.betterhealth;

public interface heartCallBack {
    void onError();

    void onWait();

    void onInstaVal(int i,int j);

    void onStableVal(int i,int j);

    void onStop();

    void onGiveUp();
}
