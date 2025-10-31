package com.ailife.betterhealth;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;

/**
 * Utility class for reading and writing sysfs files.
 * Supports both direct file I/O and shell commands (cat/echo).
 */
public class SysFsUtil {
    private static final String TAG = "SysFsUtil";
    private static final String PREF_KEY_USE_SHELL_COMMANDS = "settingSysFsUseShell";

    /**
     * Read a string from a sysfs file
     * @param context the application context
     * @param path the file path
     * @return the content as string, or null on error
     */
    public static String readFile(Context context, String path) {
        boolean useShellCommands = useShellCommands(context);
        Log.d(TAG, "readFile: " + path + " (using " + (useShellCommands ? "shell" : "direct I/O") + ")");

        if (useShellCommands) {
            return catFile(path);
        } else {
            return readFileDirectly(path);
        }
    }

    /**
     * Write a string to a sysfs file
     * @param context the application context
     * @param path the file path
     * @param value the value to write
     * @return true on success, false on error
     */
    public static boolean writeFile(Context context, String path, String value) {
        boolean useShellCommands = useShellCommands(context);
        Log.d(TAG, "writeFile: " + path + " = '" + value + "' (using " + (useShellCommands ? "shell" : "direct I/O") + ")");

        if (useShellCommands) {
            return echoToFile(path, value);
        } else {
            return writeFileDirectly(path, value);
        }
    }

    /**
     * Read a file directly using FileInputStream
     * @param path the file path
     * @return the content as string, or null on error
     */
    private static String readFileDirectly(String path) {
        FileInputStream fis = null;
        BufferedReader reader = null;

        try {
            fis = new FileInputStream(path);
            reader = new BufferedReader(new InputStreamReader(fis));
            StringBuilder sb = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(line);
            }

            String result = sb.toString().trim();
            Log.d(TAG, "readFileDirectly: Read '" + result + "' from " + path);
            return result;
        } catch (Exception e) {
            Log.e(TAG, "readFileDirectly: Error reading " + path, e);
            return null;
        } finally {
            try {
                if (reader != null) reader.close();
                if (fis != null) fis.close();
            } catch (Exception e) {
                Log.e(TAG, "readFileDirectly: Error closing streams", e);
            }
        }
    }

    /**
     * Write to a file directly using FileOutputStream
     * @param path the file path
     * @param value the value to write
     * @return true on success, false on error
     */
    private static boolean writeFileDirectly(String path, String value) {
        FileOutputStream fos = null;
        PrintStream ps = null;

        try {
            fos = new FileOutputStream(path);
            ps = new PrintStream(fos);
            ps.print(value);
            ps.flush();
            Log.d(TAG, "writeFileDirectly: Wrote '" + value + "' to " + path);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "writeFileDirectly: Error writing to " + path, e);
            return false;
        } finally {
            try {
                if (ps != null) ps.close();
                if (fos != null) fos.close();
            } catch (Exception e) {
                Log.e(TAG, "writeFileDirectly: Error closing streams", e);
            }
        }
    }

    /**
     * Read a file using the 'cat' shell command
     * @param path the file path
     * @return the content as string, or null on error
     */
    private static String catFile(String path) {
        try {
            String[] command = {"sh", "-c", "cat " + path};
            Process process = Runtime.getRuntime().exec(command);
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(line);
            }

            int exitCode = process.waitFor();
            reader.close();

            if (exitCode == 0) {
                String result = sb.toString().trim();
                Log.d(TAG, "catFile: Read '" + result + "' from " + path);
                return result;
            } else {
                Log.e(TAG, "catFile: Command failed with exit code " + exitCode);
                return null;
            }
        } catch (Exception e) {
            Log.e(TAG, "catFile: Error reading " + path, e);
            return null;
        }
    }

    /**
     * Write to a file using the 'echo' shell command
     * @param path the file path
     * @param value the value to write
     * @return true on success, false on error
     */
    private static boolean echoToFile(String path, String value) {
        try {
            String[] command = {"sh", "-c", "echo " + value + " > " + path};
            Process process = Runtime.getRuntime().exec(command);
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                Log.d(TAG, "echoToFile: Wrote '" + value + "' to " + path);
                return true;
            } else {
                Log.e(TAG, "echoToFile: Command failed with exit code " + exitCode);
                return false;
            }
        } catch (Exception e) {
            Log.e(TAG, "echoToFile: Error writing to " + path, e);
            return false;
        }
    }

    /**
     * Check if shell commands should be used based on settings
     * @param context the application context
     * @return true if shell commands should be used, false for direct I/O
     */
    private static boolean useShellCommands(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getBoolean(PREF_KEY_USE_SHELL_COMMANDS, false);
    }
}
