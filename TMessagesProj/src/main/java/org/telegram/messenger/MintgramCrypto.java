package org.telegram.messenger;

import android.text.TextUtils;
import android.util.Base64;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public class MintgramCrypto {

    public static final String PREFIX = "🔐MINT1:";
    private static final Pattern PAYLOAD_PATTERN = Pattern.compile("🔐MINT1:([A-Za-z0-9+/=]+)");
    private static final char STEALTH_START = '\u2060';
    private static final char STEALTH_END = '\u2063';
    private static final char[] ZW_ALPHABET = {'\u200B', '\u200C', '\u200D', '\uFEFF'};
    private static final SecureRandom RANDOM = new SecureRandom();

    public static boolean isValidKey(String key) {
        if (TextUtils.isEmpty(key)) {
            return false;
        }
        String trimmed = key.trim();
        for (int i = 0; i < trimmed.length(); i++) {
            if (!Character.isDigit(trimmed.charAt(i))) {
                return false;
            }
        }
        try {
            return new BigInteger(trimmed).compareTo(BigInteger.valueOf(1000)) >= 0;
        } catch (Throwable e) {
            return false;
        }
    }

    private static SecretKeySpec deriveKey(String key, byte[] salt) throws Exception {
        String normalized = new BigInteger(key.trim()).toString();
        try {
            PBEKeySpec spec = new PBEKeySpec(normalized.toCharArray(), salt, 10000, 256);
            byte[] raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return new SecretKeySpec(raw, "AES");
        } catch (Throwable ignore) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            md.update("MINTGRAM_KDF_V1".getBytes(StandardCharsets.UTF_8));
            md.update(normalized.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(md.digest(), "AES");
        }
    }

    public static String encrypt(String key, String plaintext) {
        if (!isValidKey(key) || TextUtils.isEmpty(plaintext)) {
            return null;
        }
        try {
            byte[] salt = new byte[16];
            byte[] iv = new byte[12];
            RANDOM.nextBytes(salt);
            RANDOM.nextBytes(iv);
            SecretKeySpec aesKey = deriveKey(key, salt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(128, iv));
            cipher.updateAAD("MINT1".getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] packed = new byte[salt.length + iv.length + encrypted.length];
            System.arraycopy(salt, 0, packed, 0, salt.length);
            System.arraycopy(iv, 0, packed, salt.length, iv.length);
            System.arraycopy(encrypted, 0, packed, salt.length + iv.length, encrypted.length);
            return PREFIX + Base64.encodeToString(packed, Base64.NO_WRAP);
        } catch (Throwable e) {
            FileLog.e(e);
            return null;
        }
    }

    public static String decrypt(String key, CharSequence input) {
        if (!isValidKey(key) || TextUtils.isEmpty(input)) {
            return null;
        }
        Matcher m = PAYLOAD_PATTERN.matcher(input);
        if (!m.find()) {
            return null;
        }
        try {
            byte[] packed = Base64.decode(m.group(1), Base64.DEFAULT);
            if (packed.length < 16 + 12 + 16) {
                return null;
            }
            byte[] salt = new byte[16];
            byte[] iv = new byte[12];
            byte[] cipherBytes = new byte[packed.length - 28];
            System.arraycopy(packed, 0, salt, 0, 16);
            System.arraycopy(packed, 16, iv, 0, 12);
            System.arraycopy(packed, 28, cipherBytes, 0, cipherBytes.length);
            SecretKeySpec aesKey = deriveKey(key, salt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(128, iv));
            cipher.updateAAD("MINT1".getBytes(StandardCharsets.UTF_8));
            byte[] plain = cipher.doFinal(cipherBytes);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Throwable e) {
            return null;
        }
    }

    public static boolean containsEncryptedPayload(CharSequence text) {
        return !TextUtils.isEmpty(text) && PAYLOAD_PATTERN.matcher(text).find();
    }

    public static String encodeStealth(String visible, String hidden) {
        if (TextUtils.isEmpty(hidden)) {
            return visible;
        }
        byte[] data = hidden.getBytes(StandardCharsets.UTF_8);
        StringBuilder payload = new StringBuilder();
        payload.append(STEALTH_START);
        for (byte b : data) {
            int v = b & 0xFF;
            payload.append(ZW_ALPHABET[(v >> 6) & 3]);
            payload.append(ZW_ALPHABET[(v >> 4) & 3]);
            payload.append(ZW_ALPHABET[(v >> 2) & 3]);
            payload.append(ZW_ALPHABET[v & 3]);
        }
        payload.append(STEALTH_END);
        String vis = visible == null ? "" : visible;
        if (vis.length() >= 2) {
            return vis.substring(0, 1) + payload.toString() + vis.substring(1);
        }
        String edge = vis.isEmpty() ? "." : vis;
        return edge + payload.toString() + ".";
    }

    public static boolean hasStealthPayload(CharSequence text) {
        if (TextUtils.isEmpty(text)) {
            return false;
        }
        String s = text.toString();
        int a = s.indexOf(STEALTH_START);
        int b = s.indexOf(STEALTH_END, a + 1);
        return a != -1 && b > a + 4;
    }

    public static String decodeStealth(CharSequence text) {
        if (TextUtils.isEmpty(text)) {
            return null;
        }
        String s = text.toString();
        int a = s.indexOf(STEALTH_START);
        int b = s.indexOf(STEALTH_END, a + 1);
        if (a == -1 || b <= a + 1) {
            return null;
        }
        String body = s.substring(a + 1, b);
        if (body.length() % 4 != 0) {
            return null;
        }
        byte[] out = new byte[body.length() / 4];
        for (int i = 0; i < out.length; i++) {
            int val = 0;
            for (int j = 0; j < 4; j++) {
                char c = body.charAt(i * 4 + j);
                int idx = -1;
                for (int k = 0; k < 4; k++) {
                    if (ZW_ALPHABET[k] == c) {
                        idx = k;
                        break;
                    }
                }
                if (idx == -1) {
                    return null;
                }
                val = (val << 2) | idx;
            }
            out[i] = (byte) val;
        }
        return new String(out, StandardCharsets.UTF_8);
    }

    public static String transformTextCommand(String text) {
        if (TextUtils.isEmpty(text)) {
            return text;
        }
        MintgramConfig.incrementStat("sent");
        String trimmed = text.trim();
        if (trimmed.startsWith(".encrypt ")) {
            String rest = trimmed.substring(9).trim();
            int sp = rest.indexOf(' ');
            if (sp > 0) {
                String key = rest.substring(0, sp).trim();
                String body = rest.substring(sp + 1);
                String enc = encrypt(key, body);
                if (enc != null) {
                    MintgramConfig.incrementStat("encrypted");
                    return enc;
                }
            }
            return text;
        }
        if (trimmed.startsWith(".stealth ")) {
            String rest = trimmed.substring(9);
            int bar = rest.indexOf('|');
            if (bar > 0 && bar < rest.length() - 1) {
                return encodeStealth(rest.substring(0, bar).trim(), rest.substring(bar + 1).trim());
            }
            return text;
        }
        if (trimmed.startsWith(".smallcaps ") && trimmed.length() > 11) {
            return toSmallCaps(trimmed.substring(11));
        }
        if (trimmed.startsWith(".wide ") && trimmed.length() > 6) {
            String src = trimmed.substring(6);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < src.length(); i++) {
                if (i > 0) sb.append(' ');
                sb.append(src.charAt(i));
            }
            return sb.toString();
        }
        if (trimmed.startsWith(".clap ") && trimmed.length() > 6) {
            return trimmed.substring(6).trim().replaceAll("\\s+", " 👏 ") + " 👏";
        }
        if (trimmed.startsWith(".flip ") && trimmed.length() > 6) {
            return flipText(trimmed.substring(6));
        }
        if (trimmed.startsWith(".spoiler ") && trimmed.length() > 9) {
            String[] words = trimmed.substring(9).trim().split("\\s+");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < words.length; i++) {
                if (i > 0) sb.append(' ');
                sb.append("||").append(words[i]).append("||");
            }
            return sb.toString();
        }
        if (trimmed.startsWith(".morse ") && trimmed.length() > 7) {
            return toMorse(trimmed.substring(7));
        }
        if (trimmed.startsWith(".translit ") && trimmed.length() > 10) {
            return toTranslit(trimmed.substring(10));
        }
        if (trimmed.startsWith(".zalgo ") && trimmed.length() > 7) {
            return toZalgo(trimmed.substring(7));
        }
        if (trimmed.startsWith(".binary ") && trimmed.length() > 8) {
            return toBinary(trimmed.substring(8));
        }
        if (trimmed.startsWith(".unbinary ") && trimmed.length() > 10) {
            return fromBinary(trimmed.substring(10));
        }
        if (trimmed.startsWith(".calc ") && trimmed.length() > 6) {
            return evalCalc(trimmed.substring(6));
        }
        if (".coin".equals(trimmed)) {
            return RANDOM.nextBoolean() ? "🪙 Орёл!" : "🪙 Решка!";
        }
        if (".roll".equals(trimmed) || trimmed.startsWith(".roll ")) {
            int max = 100;
            if (trimmed.length() > 6) {
                try {
                    max = Math.max(2, Math.min(1000000, Integer.parseInt(trimmed.substring(6).trim())));
                } catch (Throwable ignore) {
                }
            }
            return "🎲 Выпало: " + (RANDOM.nextInt(max) + 1) + " (из " + max + ")";
        }
        if (trimmed.startsWith(".8ball ") && trimmed.length() > 7) {
            String[] answers = {"Да, определённо!", "Скорее всего да", "Без сомнений", "Спроси позже", "Не уверен...", "Мой ответ — нет", "Весьма сомнительно", "Звёзды говорят — да ✨"};
            return "🎱 " + trimmed.substring(7).trim() + "\n→ " + answers[RANDOM.nextInt(answers.length)];
        }
        if (".time".equals(trimmed)) {
            return "🕒 " + new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(new java.util.Date());
        }
        return text;
    }

    private static String toTranslit(String s) {
        String[] ru = {"а","б","в","г","д","е","ё","ж","з","и","й","к","л","м","н","о","п","р","с","т","у","ф","х","ц","ч","ш","щ","ъ","ы","ь","э","ю","я"};
        String[] en = {"a","b","v","g","d","e","yo","zh","z","i","y","k","l","m","n","o","p","r","s","t","u","f","kh","ts","ch","sh","shch","","y","","e","yu","ya"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean upper = Character.isUpperCase(c);
            String lc = String.valueOf(Character.toLowerCase(c));
            String rep = lc;
            for (int j = 0; j < ru.length; j++) {
                if (ru[j].equals(lc)) {
                    rep = en[j];
                    break;
                }
            }
            if (upper && !rep.isEmpty()) {
                rep = Character.toUpperCase(rep.charAt(0)) + rep.substring(1);
            }
            sb.append(rep);
        }
        return sb.toString();
    }

    private static String toZalgo(String s) {
        char[] marks = {'\u030d','\u030e','\u0304','\u0305','\u033f','\u0311','\u0306','\u0310','\u0352','\u0357','\u0351','\u0307','\u0308','\u0316','\u0317','\u0318','\u0319'};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            sb.append(c);
            if (!Character.isWhitespace(c)) {
                int n = 2 + RANDOM.nextInt(3);
                for (int k = 0; k < n; k++) {
                    sb.append(marks[RANDOM.nextInt(marks.length)]);
                }
            }
        }
        return sb.toString();
    }

    private static String toBinary(String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            if (i > 0) sb.append(' ');
            String b = Integer.toBinaryString(bytes[i] & 0xFF);
            while (b.length() < 8) b = "0" + b;
            sb.append(b);
        }
        return sb.toString();
    }

    private static String fromBinary(String s) {
        try {
            String[] parts = s.trim().split("\\s+");
            byte[] out = new byte[parts.length];
            for (int i = 0; i < parts.length; i++) {
                out[i] = (byte) Integer.parseInt(parts[i], 2);
            }
            return new String(out, StandardCharsets.UTF_8);
        } catch (Throwable e) {
            return s;
        }
    }

    private static String evalCalc(String expr) {
        try {
            final String clean = expr.replaceAll("\\s+", "");
            final int[] pos = {-1, 0};
            java.util.function.IntSupplier nextChar = () -> (++pos[0] < clean.length()) ? clean.charAt(pos[0]) : -1;
            pos[1] = nextChar.getAsInt();
            class Parser {
                double parseExpression() {
                    double x = parseTerm();
                    for (;;) {
                        if (pos[1] == '+') { pos[1] = nextChar.getAsInt(); x += parseTerm(); }
                        else if (pos[1] == '-') { pos[1] = nextChar.getAsInt(); x -= parseTerm(); }
                        else return x;
                    }
                }
                double parseTerm() {
                    double x = parseFactor();
                    for (;;) {
                        if (pos[1] == '*') { pos[1] = nextChar.getAsInt(); x *= parseFactor(); }
                        else if (pos[1] == '/') { pos[1] = nextChar.getAsInt(); x /= parseFactor(); }
                        else return x;
                    }
                }
                double parseFactor() {
                    if (pos[1] == '+') { pos[1] = nextChar.getAsInt(); return parseFactor(); }
                    if (pos[1] == '-') { pos[1] = nextChar.getAsInt(); return -parseFactor(); }
                    double x;
                    int startPos = pos[0];
                    if (pos[1] == '(') {
                        pos[1] = nextChar.getAsInt();
                        x = parseExpression();
                        if (pos[1] == ')') pos[1] = nextChar.getAsInt();
                    } else if ((pos[1] >= '0' && pos[1] <= '9') || pos[1] == '.') {
                        while ((pos[1] >= '0' && pos[1] <= '9') || pos[1] == '.') pos[1] = nextChar.getAsInt();
                        x = Double.parseDouble(clean.substring(startPos, pos[0]));
                    } else {
                        throw new RuntimeException("bad");
                    }
                    return x;
                }
            }
            double val = new Parser().parseExpression();
            String res = (val == Math.rint(val)) ? String.valueOf((long) val) : String.format(Locale.US, "%.4f", val).replaceAll("0+$", "").replaceAll("\\.$", "");
            return expr.trim() + " = " + res;
        } catch (Throwable e) {
            return expr;
        }
    }

    private static String toSmallCaps(String s) {
        String norm = "abcdefghijklmnopqrstuvwxyz";
        String small = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ";
        String lower = s.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            int idx = norm.indexOf(c);
            sb.append(idx >= 0 ? small.charAt(idx) : c);
        }
        return sb.toString();
    }

    private static String flipText(String s) {
        String norm = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789?!.,";
        String flip = "ɐqɔpǝɟƃɥᴉɾʞlɯuodbɹsʇnʌʍxʎz∀qƆpƎℲפHIſʞ˥WNOԀQɹS┴∩ΛMX⅄Z0ƖᄅƐㄣϛ9ㄥ86¿¡˙'";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = s.length() - 1; i >= 0; i--) {
            char c = s.charAt(i);
            int idx = norm.indexOf(c);
            sb.append(idx >= 0 ? flip.charAt(idx) : c);
        }
        return sb.toString();
    }

    private static String toMorse(String s) {
        Map<Character, String> m = new HashMap<>();
        m.put('a', ".-"); m.put('b', "-..."); m.put('c', "-.-."); m.put('d', "-..");
        m.put('e', "."); m.put('f', "..-."); m.put('g', "--."); m.put('h', "....");
        m.put('i', ".."); m.put('j', ".---"); m.put('k', "-.-"); m.put('l', ".-..");
        m.put('m', "--"); m.put('n', "-."); m.put('o', "---"); m.put('p', ".--.");
        m.put('q', "--.-"); m.put('r', ".-."); m.put('s', "..."); m.put('t', "-");
        m.put('u', "..-"); m.put('v', "...-"); m.put('w', ".--"); m.put('x', "-..-");
        m.put('y', "-.--"); m.put('z', "--..");
        m.put('0', "-----"); m.put('1', ".----"); m.put('2', "..---"); m.put('3', "...--");
        m.put('4', "....-"); m.put('5', "....."); m.put('6', "-...."); m.put('7', "--...");
        m.put('8', "---.."); m.put('9', "----.");
        String lower = s.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (c == ' ') {
                sb.append(" / ");
            } else {
                String code = m.get(c);
                if (code != null) {
                    if (sb.length() > 0 && sb.charAt(sb.length() - 1) != ' ') sb.append(' ');
                    sb.append(code);
                }
            }
        }
        return sb.length() > 0 ? sb.toString() : s;
    }
}
