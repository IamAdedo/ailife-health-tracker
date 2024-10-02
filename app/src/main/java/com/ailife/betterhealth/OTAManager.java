package com.ailife.betterhealth;



import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.util.Log;
import android.widget.Toast;
import androidx.core.content.FileProvider;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;



public class OTAManager {
    private String url;

    private static final String CHECK_UPDATE_PATH = "https://gitlab.com/ailife8881/better-health-tracker/-/raw/master/OTA/updateInfo.html";
    private static final String FILE_NAME = "betterhealth_ota.apk";
    private static final String FILE_BASE_PATH = "file://";
    private static final String MIME_TYPE = "application/vnd.android.package-archive";
    private static final String PROVIDER_PATH = ".provider";
    private static final String APP_INSTALL_PATH = "application/vnd.android.package-archive";

    public String checkUpdate(Context context,boolean force){
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo ni = cm.getActiveNetworkInfo();
        if ((ni != null && ni.getType() == ConnectivityManager.TYPE_WIFI)||force) {
            String updateInfo = null;
            int latestVersionCode = 0;
            int versionCode = 0;
            String changeLog = "";
            try {
                updateInfo = httpGet(CHECK_UPDATE_PATH);
            } catch (IOException e) {
                e.printStackTrace();
                return "ERROR";
            }
            try {
                JSONObject json = new JSONObject(updateInfo);
                latestVersionCode = json.getInt("version");
                changeLog = json.getString("changelog");
                url = json.getString("url");
            } catch (JSONException e) {
                e.printStackTrace();
                return "ERROR";
            }
            try {
                PackageInfo pInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
                versionCode = pInfo.versionCode;
            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
                return "ERROR";
            }
            if(latestVersionCode>versionCode){
                return changeLog;
            }else{
                return "LATEST";
            }

        }
        return "ERROR";
    }


    public void enqueueDownload(Context context) {
        String destination = context.getExternalFilesDir(null).toString() + "/";
        destination += FILE_NAME;

        Uri uri = Uri.parse(FILE_BASE_PATH + destination);
        File file = new File(destination);
        if (file.exists()) file.delete();

        DownloadManager downloadManager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        Uri downloadUri = Uri.parse(url);
        DownloadManager.Request request = new DownloadManager.Request(downloadUri);
        request.setMimeType(MIME_TYPE);
        request.setTitle(context.getString(R.string.download_title));
        request.setDescription(context.getString(R.string.download_description));

        // set destination
        request.setDestinationUri(uri);

        showInstallOption(context, destination, uri);
        // Enqueue a new download and save the reference
        downloadManager.enqueue(request);
        Toast.makeText(context, context.getString(R.string.download_description), Toast.LENGTH_LONG).show();
    }

    private void showInstallOption(Context context, String destination, Uri uri) {
        // set BroadcastReceiver to install app when .apk is downloaded
        BroadcastReceiver onComplete = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        Uri contentUri = FileProvider.getUriForFile(
                                context,
                                context.getPackageName() + PROVIDER_PATH,
                                new File(destination)
                        );
                        Intent install = new Intent(Intent.ACTION_VIEW);
                        install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        install.setData(contentUri);
                        context.startActivity(install);
                    } else {
                        Intent install = new Intent(Intent.ACTION_VIEW);
                        install.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        install.setDataAndType(uri, APP_INSTALL_PATH);
                        context.startActivity(install);
                    }
                    context.unregisterReceiver(this);
                } catch (Exception e) {
                    String data = e.getMessage();
                    Log.e("Exception: ", data);
                }
            }
        };
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.registerReceiver(onComplete, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
        }
    }
    OkHttpClient client = new OkHttpClient();

    String httpGet(String url) throws IOException {
        Request request = new Request.Builder()
                .url(url)
                .build();

        try (Response response = client.newCall(request).execute()) {
            return response.body().string();
        }
    }
}
