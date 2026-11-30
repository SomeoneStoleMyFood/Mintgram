package org.telegram.messenger;

import android.content.pm.PackageManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import rikka.shizuku.Shizuku;

public class MintgramShizuku {

    public static final int REQUEST_CODE = 94821;

    public static boolean isAvailable() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean hasPermission() {
        try {
            if (!isAvailable()) {
                return false;
            }
            if (Shizuku.isPreV11()) {
                return false;
            }
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void requestPermission() {
        try {
            if (isAvailable() && !Shizuku.isPreV11() && !hasPermission()) {
                Shizuku.requestPermission(REQUEST_CODE);
            }
        } catch (Throwable ignore) {
        }
    }

    public static String exec(String command) {
        if (command == null || command.trim().isEmpty()) {
            return "Пустая команда.";
        }
        StringBuilder out = new StringBuilder();
        boolean usedShizuku = false;
        Process proc = null;
        try {
            if (hasPermission()) {
                java.lang.reflect.Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
                m.setAccessible(true);
                proc = (Process) m.invoke(null, new String[]{"sh", "-c", command}, null, null);
                usedShizuku = true;
            } else {
                proc = Runtime.getRuntime().exec(new String[]{"sh", "-c", command});
            }
            if (proc == null) {
                return "Не удалось запустить процесс.";
            }
            try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream()));
                 BufferedReader err = new BufferedReader(new InputStreamReader(proc.getErrorStream()))) {
                String line;
                int lines = 0;
                while ((line = br.readLine()) != null && lines < 80) {
                    out.append(line).append("\n");
                    lines++;
                }
                while ((line = err.readLine()) != null && lines < 100) {
                    out.append("[err] ").append(line).append("\n");
                    lines++;
                }
            }
            int code = proc.waitFor();
            String res = out.toString().trim();
            if (res.isEmpty()) {
                res = "(пустой вывод, код " + code + ")";
            }
            String mode = usedShizuku ? "Shizuku ADB" : (isAvailable() ? "App Shell (нет прав Shizuku)" : "App Shell (Shizuku не запущен)");
            return "[" + mode + " | exit " + code + "]\n" + res;
        } catch (Throwable t) {
            return "Ошибка выполнения: " + t.getMessage();
        } finally {
            if (proc != null) {
                try {
                    proc.destroy();
                } catch (Throwable ignore) {
                }
            }
        }
    }
}
