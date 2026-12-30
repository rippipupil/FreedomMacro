package app.freedommacro.ui;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.input.InputManager;
import android.os.Build;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.InputDevice;
import android.view.WindowManager;

import java.io.File;
import java.net.InetSocketAddress;
import java.net.Socket;

/** Datos del dispositivo que deciden qué método de entrada es posible. */
final class DeviceInfo {
    private DeviceInfo() { }

    static void collect(Context c) {
        Lab.put("Android", Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")");
        Lab.put("Modelo", Build.MANUFACTURER + " " + Build.MODEL);
        Lab.put("Procesador", String.join(", ", Build.SUPPORTED_ABIS) + " · " + Runtime.getRuntime().availableProcessors() + " núcleos");
        Lab.put("Núcleo", System.getProperty("os.version"));
        ActivityManager.MemoryInfo mem = new ActivityManager.MemoryInfo();
        c.getSystemService(ActivityManager.class).getMemoryInfo(mem);
        Lab.put("RAM", mem.totalMem / (1 << 20) + " MB");
        DisplayMetrics d = new DisplayMetrics();
        c.getSystemService(WindowManager.class).getDefaultDisplay().getRealMetrics(d);
        Lab.put("Pantalla", d.widthPixels + "x" + d.heightPixels + " · " + d.densityDpi + " dpi");
        Lab.put("Roblox", roblox(c));
        Lab.put("Orden su", find("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/vendor/bin/su", "/debug_ramdisk/su"));
        Lab.put("/dev/uhid", exists("/dev/uhid"));
        Lab.put("/dev/uinput", exists("/dev/uinput"));
        Lab.put("Depuración ADB", setting(c, "adb_enabled") + " · inalámbrica " + setting(c, "adb_wifi_enabled") + " · puerto 5555 " + port(5555));
        StringBuilder in = new StringBuilder();
        InputManager m = c.getSystemService(InputManager.class);
        for (int id : m.getInputDeviceIds()) {
            InputDevice dev = m.getInputDevice(id);
            if (dev != null) in.append(in.length() == 0 ? "" : "; ").append(dev.getName()).append(" [").append(Integer.toHexString(dev.getSources())).append(']');
        }
        Lab.put("Entradas", in.toString());
    }

    private static String roblox(Context c) {
        try { return c.getPackageManager().getPackageInfo("com.roblox.client", 0).versionName; }
        catch (PackageManager.NameNotFoundException e) { return "no instalado"; }
    }

    private static String find(String... paths) {
        for (String p : paths) if (new File(p).exists()) return p;
        return "no encontrada";
    }

    private static String exists(String path) { return new File(path).exists() ? "existe" : "no se ve desde la app"; }

    private static String setting(Context c, String name) {
        String v = Settings.Global.getString(c.getContentResolver(), name);
        return "1".equals(v) ? "sí" : v == null ? "?" : "no";
    }

    private static String port(int port) {
        try (Socket s = new Socket()) { s.connect(new InetSocketAddress("127.0.0.1", port), 300); return "abierto"; }
        catch (Exception e) { return "cerrado"; }
    }
}
