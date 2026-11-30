package org.telegram.messenger;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextUtils;

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;

import java.util.Locale;

public class MintgramCommands {

    public static boolean handleOutgoing(SendMessagesHelper.SendMessageParams params) {
        MintgramConfig.ensureLoaded();
        if (!MintgramConfig.chatCommandsEnabled || params == null || TextUtils.isEmpty(params.message)) {
            return false;
        }
        String raw = params.message.trim();
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.equals(".ping") || lower.equals("/ping")) {
            handlePing(params);
            return true;
        }
        if (lower.equals(".info") || lower.equals(".device") || lower.equals(".sysinfo")) {
            handleDeviceInfo(params);
            return true;
        }
        if (lower.startsWith(".sh ") || lower.startsWith(".adb ") || lower.startsWith(".shizuku ")) {
            int sp = raw.indexOf(' ');
            String cmd = sp > 0 ? raw.substring(sp + 1).trim() : "";
            handleShell(params, cmd);
            return true;
        }
        if (lower.equals(".linux") || lower.equals(".kernel") || lower.equals(".neofetch")) {
            params.message = MintgramLinux.getKernelFetch();
            return false;
        }
        if (lower.startsWith(".lx ")) {
            String cmd = raw.substring(4).trim();
            handleLinux(params, cmd);
            return true;
        }
        if (lower.equals(".mint") || lower.equals(".commands")) {
            params.message =
                    "🌿 Команды Mintgram:\n" +
                    "• .ping — замер пинга Telegram DC\n" +
                    "• .info — инфо о телефоне и клиенте\n" +
                    "• .linux / .neofetch — инфо о ядре Linux\n" +
                    "• .lx <cmd> — Linux-команда (BusyBox)\n" +
                    "• .sh <cmd> / .adb <cmd> — команда через Shizuku\n" +
                    "• .mint — список команд";
            return false;
        }
        return false;
    }

    private static void handlePing(SendMessagesHelper.SendMessageParams orig) {
        final int account = UserConfig.selectedAccount;
        final long start = SystemClock.elapsedRealtime();
        TLRPC.TL_help_getConfig req = new TLRPC.TL_help_getConfig();
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            long rtt = SystemClock.elapsedRealtime() - start;
            String text = String.format(
                    Locale.US,
                    "🌿 Pong!\n• Telegram DC RTT: %d ms\n• Версия: Mintgram %s",
                    rtt,
                    MintgramUpdater.CURRENT_TAG
            );
            sendReplacement(account, orig, text);
        }));
    }

    private static void handleDeviceInfo(SendMessagesHelper.SendMessageParams orig) {
        final int account = UserConfig.selectedAccount;
        StringBuilder sb = new StringBuilder();
        sb.append("🌿 Инфо об устройстве\n");
        sb.append("• Модель: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        sb.append("• Android: ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("• ABI: ").append(Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "unknown").append("\n");
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx != null) {
                ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
                if (am != null) {
                    ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                    am.getMemoryInfo(mi);
                    long availMb = mi.availMem / (1024L * 1024L);
                    long totalMb = mi.totalMem / (1024L * 1024L);
                    sb.append("• RAM: ").append(availMb).append(" / ").append(totalMb).append(" MB свободно\n");
                }
                Intent batt = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                if (batt != null) {
                    int level = batt.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int scale = batt.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    if (level >= 0 && scale > 0) {
                        sb.append("• Батарея: ").append((level * 100) / scale).append("%\n");
                    }
                }
            }
        } catch (Throwable ignore) {
        }
        String shizukuState = MintgramShizuku.hasPermission()
                ? "Подключён (права выданы)"
                : (MintgramShizuku.isAvailable() ? "Запущен (нужны права)" : "Не запущен");
        sb.append("• Shizuku: ").append(shizukuState).append("\n");
        sb.append("• Клиент: Mintgram ").append(MintgramUpdater.CURRENT_TAG);
        sendReplacement(account, orig, sb.toString());
    }

    private static void handleShell(SendMessagesHelper.SendMessageParams orig, String cmd) {
        final int account = UserConfig.selectedAccount;
        if (!MintgramModules.isEnabled(MintgramModules.ID_SHIZUKU)) {
            sendReplacement(account, orig, "Модуль «Shizuku & ADB Команды» не установлен/отключён.\nОткройте Настройки Mintgram → Модули Mintgram.");
            return;
        }
        if (TextUtils.isEmpty(cmd)) {
            sendReplacement(account, orig, "Использование: .adb <команда> или .sh <команда>");
            return;
        }
        if (MintgramShizuku.isAvailable() && !MintgramShizuku.hasPermission()) {
            MintgramShizuku.requestPermission();
        }
        Utilities.globalQueue.postRunnable(() -> {
            String output = MintgramShizuku.exec(cmd);
            if (output.length() > 3500) {
                output = output.substring(0, 3500) + "\n... (обрезано)";
            }
            final String msg = "$ " + cmd + "\n\n" + output;
            AndroidUtilities.runOnUIThread(() -> sendReplacement(account, orig, msg));
        });
    }

    private static void handleLinux(SendMessagesHelper.SendMessageParams orig, String cmd) {
        final int account = UserConfig.selectedAccount;
        Utilities.globalQueue.postRunnable(() -> {
            String output = MintgramLinux.exec(cmd);
            if (output.length() > 3500) {
                output = output.substring(0, 3500) + "\n... (обрезано)";
            }
            final String msg = "🐧 $ " + cmd + "\n\n" + output;
            AndroidUtilities.runOnUIThread(() -> sendReplacement(account, orig, msg));
        });
    }

    private static void sendReplacement(int account, SendMessagesHelper.SendMessageParams orig, String text) {
        SendMessagesHelper.SendMessageParams p = new SendMessagesHelper.SendMessageParams();
        p.peer = orig.peer;
        p.message = text;
        p.replyToMsg = orig.replyToMsg;
        p.replyToTopMsg = orig.replyToTopMsg;
        p.notify = orig.notify;
        SendMessagesHelper.getInstance(account).sendMessage(p);
    }
}
