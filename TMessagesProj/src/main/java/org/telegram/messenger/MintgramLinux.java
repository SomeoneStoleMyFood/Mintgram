package org.telegram.messenger;

import android.os.Build;
import android.system.Os;
import android.system.StructUtsname;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.util.Locale;

public class MintgramLinux {

    public static String getKernelFetch() {
        StringBuilder sb = new StringBuilder();
        sb.append("🐧 Linux Kernel & System\n");
        try {
            StructUtsname u = Os.uname();
            sb.append("• Kernel: ").append(u.sysname).append(" ").append(u.release).append("\n");
            sb.append("• Arch: ").append(u.machine).append("\n");
            sb.append("• Host: ").append(u.nodename).append("\n");
        } catch (Throwable t) {
            sb.append("• Arch: ").append(Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "unknown").append("\n");
        }
        String procVer = readFirstLine("/proc/version");
        if (!procVer.isEmpty()) {
            if (procVer.length() > 140) procVer = procVer.substring(0, 140) + "...";
            sb.append("• /proc/version: ").append(procVer).append("\n");
        }
        String load = readFirstLine("/proc/loadavg");
        if (!load.isEmpty()) {
            sb.append("• Load Avg: ").append(load).append("\n");
        }
        String uptime = readFirstLine("/proc/uptime");
        if (!uptime.isEmpty()) {
            try {
                double sec = Double.parseDouble(uptime.split("\\s+")[0]);
                int mins = (int) (sec / 60);
                int hrs = mins / 60;
                sb.append("• Uptime: ").append(hrs).append("ч ").append(mins % 60).append("м\n");
            } catch (Throwable ignore) {
            }
        }
        sb.append("• Cores: ").append(Runtime.getRuntime().availableProcessors()).append("\n");
        File bb = MintgramModules.getBusyboxFile();
        sb.append("• BusyBox CLI: ").append(MintgramModules.isEnabled(MintgramModules.ID_LINUX) && bb.exists()
                ? "Установлен (" + AndroidUtilities.formatFileSize(bb.length()) + ")"
                : "Не установлен (Настройки → Модули)");
        return sb.toString();
    }

    public static String exec(String command) {
        if (!MintgramModules.isEnabled(MintgramModules.ID_LINUX)) {
            return "Модуль «Ядро Linux & BusyBox CLI» не установлен или отключён.\nОткройте Настройки Mintgram → Модули Mintgram и скачайте его.";
        }
        if (command == null || command.trim().isEmpty()) {
            return "Использование: .lx <linux-команда> (например: .lx uname -a или .lx ls -la /)";
        }
        File bb = MintgramModules.getBusyboxFile();
        String binDir = bb.getParentFile() != null ? bb.getParentFile().getAbsolutePath() : "";
        String wrapped = bb.exists()
                ? "export PATH=\"" + binDir + ":$PATH\"; \"" + bb.getAbsolutePath() + "\" sh -c " + shellQuote(command)
                : command;

        if (MintgramShizuku.hasPermission()) {
            return MintgramShizuku.exec(wrapped);
        }

        StringBuilder out = new StringBuilder();
        Process proc = null;
        try {
            proc = Runtime.getRuntime().exec(new String[]{"sh", "-c", wrapped});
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
                res = "(пустой вывод, exit " + code + ")";
            }
            return String.format(Locale.US, "[Linux BusyBox | exit %d]\n%s", code, res);
        } catch (Throwable t) {
            return "Ошибка Linux CLI: " + t.getMessage();
        } finally {
            if (proc != null) {
                try {
                    proc.destroy();
                } catch (Throwable ignore) {
                }
            }
        }
    }

    private static String shellQuote(String s) {
        return "'" + s.replace("'", "'\"'\"'") + "'";
    }

    private static String readFirstLine(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String l = br.readLine();
            return l == null ? "" : l.trim();
        } catch (Throwable t) {
            return "";
        }
    }
}
