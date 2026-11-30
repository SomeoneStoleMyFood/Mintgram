package org.telegram.messenger;

import android.app.Activity;

import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.io.File;
import java.util.Collections;
import java.util.List;

public class MintgramPlugins {

    public static class PluginInfo {
        public String id = "";
        public String name = "";
        public String description = "";
        public String author = "";
        public String version = "";
        public String fileName = "";
        public boolean enabled = false;

        public boolean hasSettings() {
            return false;
        }
    }

    public static void init() {
    }

    public static void checkAndShowCrashDialog(Activity activity) {
    }

    public static void setPluginsSystemEnabled(boolean enabled) {
    }

    public static List<PluginInfo> getPlugins() {
        return Collections.emptyList();
    }

    public static boolean isPluginFile(String fileName, File f) {
        return false;
    }

    public static void openPluginInstallDialog(File f, String fileName, Activity activity, Theme.ResourcesProvider resourcesProvider) {
    }

    public static boolean processOutgoingMessageParams(SendMessagesHelper.SendMessageParams params) {
        return true;
    }

    public static List<String> getPluginCommands() {
        return Collections.emptyList();
    }

    public static String getLogs() {
        return "Mintgram Lite: система плагинов отключена для максимальной скорости и минимального веса.";
    }

    public static void clearLogs() {
    }

    public static void showPluginSettingsSheet(Activity activity, PluginInfo info, Theme.ResourcesProvider resourcesProvider, Runnable onChanged) {
    }

    public static void deletePlugin(PluginInfo info) {
    }

    public static boolean importPlugin(String name, byte[] data) {
        return false;
    }
}
