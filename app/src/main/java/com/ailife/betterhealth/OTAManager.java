package com.ailife.betterhealth;



import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import androidx.preference.PreferenceManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;



public class OTAManager {


    private static final String CHECK_UPDATE_PATH = "https://gitlab.com/ailife8881/better-health-tracker/-/raw/master/OTA/updateInfo.html";
    private static final String FILE_NAME = "betterhealth_ota.apk";
    private static final String FILE_BASE_PATH = "file://";
    private static final String MIME_TYPE = "application/vnd.android.package-archive";
    private static final String PROVIDER_PATH = ".provider";
    private static final String APP_INSTALL_PATH = "application/vnd.android.package-archive";
    Context context;
    String otaurl;

    public OTAManager(Context context) {
        this.context = context;
    }

    public void checkUpdate(boolean force){
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo ni = cm.getActiveNetworkInfo();
        if ((ni != null && ni.getType() == ConnectivityManager.TYPE_WIFI)||force) {

            try {
                httpGet(CHECK_UPDATE_PATH);
            } catch (IOException e) {
                e.printStackTrace();

            }

        }

    }


    public void enqueueDownload() {
        String destination = context.getExternalFilesDir(null).toString() + "/";
        destination += FILE_NAME;

        Uri uri = Uri.parse(FILE_BASE_PATH + destination);
        File file = new File(destination);
        if (file.exists()) file.delete();

        DownloadManager downloadManager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        Uri downloadUri = Uri.parse(otaurl);
        DownloadManager.Request request = new DownloadManager.Request(downloadUri);
        request.setMimeType(MIME_TYPE);
        request.setTitle(context.getString(R.string.download_title));
        request.setDescription(context.getString(R.string.download_description));

        // set destination
        request.setDestinationInExternalFilesDir(context, null,
                File.separator + FILE_NAME);
        //todo: "Inserting private file: Android/data/com.ailife.betterhealth/files/ is not allowed" false error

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
                Log.d("OTA", "on download complete");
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
                        install.setDataAndType(contentUri, "application/vnd.android.package-archive");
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
            context.registerReceiver(onComplete, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_NOT_EXPORTED);
        //}else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        //    context.registerReceiver(onComplete, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
        }
    }
    static OkHttpClient client = new OkHttpClient();

    void httpGet(String url) throws IOException {

        Request request = new Request.Builder()
                .url(url)
                .build();

        Call call = client.newCall(request);
        call.enqueue(new Callback() {
            public void onResponse(Call call, Response response) throws IOException {
                String updateInfo = null;
                int latestVersionCode = 0;
                int versionCode = 0;
                String changeLog = "";

                if(response.code()!=200){
                    Looper.prepare();
                    Toast.makeText(context, context.getString(R.string.server_error), Toast.LENGTH_SHORT).show();
                    Looper.loop();
                }
                try {
                    JSONObject json = new JSONObject(response.body().string());
                    latestVersionCode = json.getInt("version");
                    changeLog = json.getString("changelog");
                    otaurl = json.getString("url");
                } catch (JSONException e) {
                    e.printStackTrace();
                    Looper.prepare();
                    Toast.makeText(context, context.getString(R.string.unknown_error), Toast.LENGTH_SHORT).show();
                    Looper.loop();
                }
                try {
                    PackageInfo pInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
                    versionCode = pInfo.versionCode;
                } catch (PackageManager.NameNotFoundException e) {
                    e.printStackTrace();
                    Looper.prepare();
                    Toast.makeText(context, context.getString(R.string.unknown_error), Toast.LENGTH_SHORT).show();
                    Looper.loop();
                }
                if(latestVersionCode>versionCode){
                    /*
                    Looper.prepare();
                    Toast.makeText(context, changeLog, Toast.LENGTH_SHORT).show();
                    Looper.loop();
                    */
                    updateDialog(changeLog);

                }else{
                    Looper.prepare();
                    Toast.makeText(context, context.getString(R.string.running_latest), Toast.LENGTH_SHORT).show();
                    Looper.loop();
                }


            }

            public void onFailure(Call call, IOException e) {
                Looper.prepare();
                Toast.makeText(context, context.getString(R.string.server_error), Toast.LENGTH_SHORT).show();
                Looper.loop();
            }
        });

    }
    private void updateDialog(String changelog){
        AlertDialog.Builder builder = new AlertDialog.Builder(context, R.style.AppCompatAlert);
        Looper.prepare();
        builder.setTitle(context.getString(R.string.update_dialog_title))
                .setMessage(changelog)
                .setCancelable(true)
                .setPositiveButton(context.getString(R.string.update_dialog_yes), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        enqueueDownload();
                    }
                }).setNegativeButton(context.getString(R.string.update_dialog_disable), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Toast.makeText(context, context.getString(R.string.update_disable), Toast.LENGTH_SHORT).show();
                        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
                        SharedPreferences.Editor prefEditor = sp.edit();
                        prefEditor.putBoolean("settingAutoUpdateEnabled", false);
                        prefEditor.apply();
                    }
                }).setNeutralButton(context.getString(R.string.update_dialog_later), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {

                    }
                }).show();
        Looper.loop();
    }
}
