package app.freedommacro.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import app.freedommacro.core.Config;
import app.freedommacro.core.Field;
import app.freedommacro.core.Nectar;
import app.freedommacro.core.Pattern;
import app.freedommacro.core.Pickup;
import app.freedommacro.core.PlanterType;
import app.freedommacro.core.Planters;
import app.freedommacro.helper.HelperClient;

/** Ajustes de la macro y prueba de teclado. El control en marcha está en el panel flotante. */
public final class MainActivity extends Activity {
    private TextView status, report;
    private Button test, roblox;
    private final List<Runnable> rows = new ArrayList<>();
    private Config c;
    private volatile boolean testing;
    private volatile String keySeen, mouseSeen;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        c = Lab.config(this);
        getWindow().setStatusBarColor(Style.BG);
        getWindow().setNavigationBarColor(Style.BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = Style.dp(this, 20);
        page.setPadding(pad, pad, pad, pad);

        page.addView(Style.text(this, "FreedomMacro", 24, Style.TEXT, true));
        page.addView(Style.text(this, "Versión 0.2 · Colmena azul", 14, Style.DIM, false));

        LinearLayout one = card(page, "1. Probar el teclado", "Pide permiso de root y prueba tres formas de enviar teclas. Si sale un aviso, acéptalo.");
        test = Style.button(this, "Probar teclado", true, v -> runTest());
        one.addView(test, Style.below(this, 12));
        status = Style.text(this, "", 14, Style.HONEY, false);
        one.addView(status, Style.below(this, 8));

        LinearLayout two = card(page, "2. Abrir el juego", "En el panel flotante: «Teclas» comprueba qué forma mueve al personaje, «Rutas» guarda la vista de la colmena y prueba los caminos, y «Empezar» pone la macro en marcha.");
        roblox = Style.button(this, "Abrir Roblox con el panel", true, v -> openRoblox());
        two.addView(roblox, Style.below(this, 12));

        settings(page);

        LinearLayout three = card(page, "Informe", "Copia el informe y pégalo en el chat. Las capturas quedan en Download/FreedomMacro; en ellas se ve tu nombre de usuario.");
        three.addView(Style.button(this, "Copiar informe", false, v -> copy()), Style.below(this, 12));
        report = Style.text(this, "", 12, Style.DIM, false);
        report.setTextIsSelectable(true);
        three.addView(report, Style.below(this, 12));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Style.BG);
        scroll.setFitsSystemWindows(true);
        scroll.addView(page);
        setContentView(scroll);
        Lab.WORK.execute(() -> { DeviceInfo.collect(this); refresh(); });
    }

    @Override protected void onResume() {
        super.onResume();
        roblox.setEnabled(!testing);
        report.setText(Lab.report());
        updateRows();
    }

    private LinearLayout card(LinearLayout page, String title, String body) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = Style.dp(this, 16);
        c.setPadding(p, p, p, p);
        c.setBackground(Style.round(this, Style.CARD, 14));
        c.addView(Style.text(this, title, 17, Style.TEXT, true));
        c.addView(Style.text(this, body, 14, Style.DIM, false), Style.below(this, 4));
        page.addView(c, Style.below(this, 16));
        return c;
    }

    // ---- Ajustes

    private void settings(LinearLayout page) {
        LinearLayout f = card(page, "Farmear", "Las rutas de los campos ya vienen puestas (son las de Natro Macro). La posición se cuenta desde el centro.");
        choice(f, "Campo", "campo", Field.values(), x -> x.label, c.field());
        choice(f, "Patrón", "patron", Pattern.values(), x -> x.label, c.pattern());
        number(f, "Tamaño del patrón", "tamano", "studs", c::span);
        number(f, "Separación entre pasadas", "separacion", "studs", c::gap);
        number(f, "Tiempo máximo", "minutos", "min", c::gatherMinutes);
        number(f, "Volver con la mochila al", "mochila", "%", c::packLimit);
        choice(f, "Posición en el campo", "posicion", Config.Spot.values(), x -> x.label, c.spot());
        number(f, "Sprinklers", "sprinklers", "(0 a 4)", c::sprinklers);
        number(f, "Tecla del sprinkler", "sprinkler.tecla", "", c::sprinklerKey);

        LinearLayout h = card(page, "Personaje y colmena", "Las rutas se calculan con estos datos: ponlos bien antes de empezar. La velocidad es la que marca el juego sin Haste.");
        List<String> hives = new ArrayList<>(List.of("1 · la más cercana al cañón rojo", "2", "3", "4", "5", "6 · la más lejana"));
        line(h, "Número de colmena", () -> c.slot() == 0 ? "Sin elegir" : "" + c.slot(), () -> pick("Número de colmena", hives, List.of("1", "2", "3", "4", "5", "6"), "hueco"));
        number(h, "Abejas", "abejas", "", c::bees);
        line(h, "Velocidad", () -> speed(), () -> ask("Velocidad", speed(), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, null, s -> { if (!s.isEmpty()) c.set("velocidad", s); }));
        toggle(h, "Ir siempre andando, sin cañón", "andando");
        number(h, "Convertir como mucho", "convertir.max", "min", c::convertMinutes);
        number(h, "Convertir si no veo la mochila", "convertir.ciego", "s", c::convertBlindSeconds);
        number(h, "Espera para el globo", "globo", "s", c::balloonSeconds);
        text(h, "Servidor privado", "servidor", "Enlace de Roblox (vacío: servidor público)");

        LinearLayout p = card(page, "Recoger", "Las rutas ya vienen puestas. Si grabas la tuya, no pulses E al final.");
        for (Pickup x : Pickup.values()) toggle(p, x.label + " · " + (x.minutes < 60 ? x.minutes + " min" : x.minutes / 60 + " h"), "recoger." + x);

        LinearLayout m = card(page, "Macetas y néctar", "Pon cada maceta en la barra rápida. La macro elige el campo entre los que permiten tus abejas, según el néctar que falte.");
        for (int i = 0; i < Planters.SLOTS; i++) {
            int slot = i;
            Planters pl = new Planters(c);
            List<String> labels = new ArrayList<>(), values = new ArrayList<>();
            labels.add("Ninguna");
            values.add(null);
            for (PlanterType t : PlanterType.values()) { labels.add(t.label); values.add(t.name()); }
            line(m, "Maceta " + (i + 1), () -> {
                PlanterType t = pl.type(slot);
                Field at = pl.planted(slot);
                return t == null ? "Ninguna" : t.label + (at == null ? "" : " en " + at.label);
            }, () -> pick("Maceta " + (slot + 1), labels, values, "maceta." + slot + ".tipo"));
            number(m, "Tecla de la maceta " + (i + 1), "maceta." + slot + ".tecla", "", () -> pl.key(slot));
        }
        for (Nectar n : Nectar.values()) number(m, "Objetivo de " + n.label, "nectar." + n, "%", () -> c.target(n));
        m.addView(Style.button(this, "He recogido las macetas a mano", false, v -> {
            for (int i = 0; i < Planters.SLOTS; i++) new Planters(c).forget(i);
            updateRows();
        }), Style.below(this, 12));

        LinearLayout b = card(page, "Barra rápida mientras farmea", "Usa el objeto cada tantos segundos. 0 lo apaga. No pongas aquí el sprinkler ni las macetas.");
        for (int i = 1; i <= 7; i++) { int n = i; number(b, "Hueco " + i, "barra." + i, "s", () -> c.num("barra." + n, 0)); }

        LinearLayout r = card(page, "Copia de tus rutas grabadas", "Guárdalas en un sitio seguro: al desinstalar la app se borran.");
        r.addView(Style.button(this, "Copiar rutas", false, v -> clip("Rutas FreedomMacro", Routes.export(c))), Style.below(this, 12));
        r.addView(Style.button(this, "Pegar rutas", false, v -> {
            ClipData d = getSystemService(ClipboardManager.class).getPrimaryClip();
            int n = d == null || d.getItemCount() == 0 ? 0 : Routes.load(c, d.getItemAt(0).coerceToText(this).toString());
            Toast.makeText(this, n == 0 ? "No hay rutas válidas en el portapapeles" : n + " rutas guardadas", Toast.LENGTH_SHORT).show();
        }), Style.below(this, 8));
    }

    private void line(LinearLayout card, String label, Supplier<String> value, Runnable onClick) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Style.dp(this, 48));
        r.addView(Style.text(this, label, 15, Style.TEXT, false), new LinearLayout.LayoutParams(0, -2, 1));
        TextView v = Style.text(this, value.get(), 15, Style.HONEY, false);
        v.setGravity(Gravity.END);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = Style.dp(this, 12);
        r.addView(v, p);
        r.setOnClickListener(x -> onClick.run());
        card.addView(r);
        rows.add(() -> v.setText(value.get()));
    }

    private String speed() { return c.speed() % 1 == 0 ? "" + (int) c.speed() : "" + c.speed(); }

    private void updateRows() { for (Runnable r : rows) r.run(); }

    private void pick(String title, List<String> labels, List<String> values, String key) {
        new AlertDialog.Builder(this).setTitle(title).setItems(labels.toArray(new String[0]), (d, i) -> { c.set(key, values.get(i)); updateRows(); }).show();
    }

    private <T extends Enum<T>> void choice(LinearLayout card, String label, String key, T[] all, Function<T, String> name, T def) {
        List<String> labels = new ArrayList<>(), values = new ArrayList<>();
        for (T t : all) { labels.add(name.apply(t)); values.add(t.name()); }
        line(card, label, () -> name.apply(c.pick(key, def)), () -> pick(label, labels, values, key));
    }

    private void number(LinearLayout card, String label, String key, String unit, IntSupplier value) {
        line(card, label, () -> (value.getAsInt() + " " + unit).trim(), () -> ask(label, "" + value.getAsInt(), InputType.TYPE_CLASS_NUMBER, null, s -> { if (!s.isEmpty()) c.set(key, s); }));
    }

    private void text(LinearLayout card, String label, String key, String hint) {
        line(card, label, () -> c.get(key, "").isEmpty() ? "Público" : "Configurado", () -> ask(label, c.get(key, ""), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI, hint, s -> c.set(key, s)));
    }

    private void ask(String title, String now, int type, String hint, Consumer<String> save) {
        EditText e = new EditText(this);
        e.setInputType(type);
        e.setText(now);
        e.setHint(hint);
        e.selectAll();
        new AlertDialog.Builder(this).setTitle(title).setView(e).setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (d, i) -> { save.accept(e.getText().toString().trim()); updateRows(); }).show();
    }

    private void toggle(LinearLayout card, String label, String key) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextSize(15);
        s.setTextColor(Style.TEXT);
        s.setMinHeight(Style.dp(this, 48));
        s.setChecked(c.on(key));
        s.setOnCheckedChangeListener((v, on) -> c.set(key, on));
        card.addView(s, new LinearLayout.LayoutParams(-1, -2));
    }

    private void refresh() { runOnUiThread(() -> report.setText(Lab.report())); }

    private void say(String s) { runOnUiThread(() -> status.setText(s)); }

    private void runTest() {
        test.setEnabled(false);
        roblox.setEnabled(false);
        testing = true;
        status.setText("Pidiendo root…");
        Lab.WORK.execute(() -> {
            int working = 0;
            try {
                HelperClient h = Lab.helper(this);
                Lab.put("Root", "sí");
                for (String m : Lab.METHODS) {
                    say("Probando " + m + "…");
                    if (testMethod(h, m)) working++;
                    refresh();
                }
                try { Lab.put("Captura con root", h.ask("mark")); } catch (Exception e) { Lab.put("Captura con root", "falla: " + e.getMessage()); }
                say(working + " de " + Lab.METHODS.length + " formas funcionan en esta app. Falta probarlas en Roblox.");
            } catch (Exception e) {
                Lab.put("Root", "no: " + e.getMessage());
                say("No se pudo usar root. Copia el informe y envíamelo: hay otras vías según lo que diga.");
            }
            testing = false;
            runOnUiThread(() -> { test.setEnabled(true); roblox.setEnabled(true); report.setText(Lab.report()); });
        });
    }

    private boolean testMethod(HelperClient h, String method) throws InterruptedException {
        String result;
        boolean ok = false;
        try {
            h.ask("open " + method);
            boolean device = method.equals("inject") || Lab.waitForDevice(this, 5000);
            keySeen = mouseSeen = null;
            // Android puede tardar en atender un teclado recién conectado: se repite hasta 4 veces
            for (int i = 0; device && i < 4 && (keySeen == null || mouseSeen == null); i++) {
                Thread.sleep(700);
                h.ask("kd W");
                Thread.sleep(80);
                h.ask("ku W");
                h.ask("move " + (i % 2 == 0 ? 30 : -30) + " 0");
                for (int t = 0; t < 10 && (keySeen == null || mouseSeen == null); t++) Thread.sleep(100);
            }
            ok = keySeen != null;
            result = (device ? "" : "Android no ve el dispositivo · ") + "tecla " + (ok ? "recibida (" + keySeen + ")" : "NO recibida")
                    + " · ratón " + (mouseSeen != null ? "recibido" : "NO recibido");
        } catch (java.io.IOException e) { result = "falla: " + e.getMessage(); }
        try { h.ask("close"); } catch (java.io.IOException ignored) { }
        Lab.put("App · " + method, result);
        return ok;
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (testing && e.getKeyCode() == KeyEvent.KEYCODE_W) {
            InputDevice d = e.getDevice();
            if (e.getAction() == KeyEvent.ACTION_DOWN) keySeen = "dispositivo " + e.getDeviceId() + (d == null ? "" : " «" + d.getName() + "»") + ", fuente " + Integer.toHexString(e.getSource());
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (testing && e.isFromSource(InputDevice.SOURCE_MOUSE)) mouseSeen = "sí";
        return super.dispatchGenericMotionEvent(e);
    }

    private void openRoblox() {
        Intent game = getPackageManager().getLaunchIntentForPackage("com.roblox.client");
        if (game == null) { status.setText("Roblox no está instalado en este dispositivo."); return; }
        roblox.setEnabled(false);
        Lab.WORK.execute(() -> {
            // Con root el permiso del panel se concede directamente: hay móviles en la nube sin esa pantalla de ajustes
            if (!Settings.canDrawOverlays(this)) try { Lab.helper(this).ask("allow-overlay"); Thread.sleep(300); } catch (Exception e) { Lab.put("Panel flotante", "falla: " + e.getMessage()); }
            runOnUiThread(() -> {
                roblox.setEnabled(true);
                if (!Settings.canDrawOverlays(this)) {
                    status.setText("Activa «Mostrar sobre otras apps» para FreedomMacro en los ajustes del teléfono.");
                    return;
                }
                startForegroundService(new Intent(this, OverlayService.class));
                startActivity(game);
            });
        });
    }

    private void copy() { clip("Informe FreedomMacro", Lab.report()); }

    private void clip(String name, String text) {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(name, text));
        Toast.makeText(this, text.isEmpty() ? "No hay nada que copiar" : "Copiado", Toast.LENGTH_SHORT).show();
    }
}
