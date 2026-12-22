package com.horic.vpnultra;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.wireguard.android.backend.GoBackend;
import com.wireguard.android.backend.Tunnel;
import com.wireguard.config.Config;

import java.io.BufferedReader;
import java.io.StringReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int VPN_REQUEST = 701;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private GoBackend backend;
    private EditText configInput;
    private TextView status;
    private Button connectButton;
    private boolean waitingForPermission = false;

    private final Tunnel tunnel = new Tunnel() {
        @Override public String getName() { return "HoricVPN"; }
        @Override public void onStateChange(State newState) {
            runOnUiThread(() -> showStatus(newState == State.UP ? "ЗАЩИЩЁННОЕ ПОДКЛЮЧЕНИЕ" : "НЕ ПОДКЛЮЧЕНО",
                    newState == State.UP));
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        backend = new GoBackend(getApplicationContext());
        buildScreen();
        configInput.setText(getPreferences(MODE_PRIVATE).getString("wg_config", ""));
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(8, 12, 24));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(28), dp(22), dp(28));
        scroll.addView(page);

        TextView brand = new TextView(this);
        brand.setText("HORIC  /  VPN ULTRA");
        brand.setTextColor(Color.WHITE);
        brand.setTextSize(25);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(brand);

        TextView sub = new TextView(this);
        sub.setText("PRIVATE NETWORK  •  WIREGUARD");
        sub.setTextColor(Color.rgb(91, 220, 207));
        sub.setTextSize(11);
        sub.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.topMargin = dp(7);
        page.addView(sub, subLp);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(18), dp(24), dp(18), dp(24));
        panel.setBackground(round(Color.rgb(17, 26, 45), 24, Color.rgb(35, 57, 82)));
        LinearLayout.LayoutParams panelLp = new LinearLayout.LayoutParams(-1, -2);
        panelLp.topMargin = dp(28);
        page.addView(panel, panelLp);

        TextView orb = new TextView(this);
        orb.setText("◉");
        orb.setTextSize(52);
        orb.setTextColor(Color.rgb(91, 220, 207));
        panel.addView(orb);

        status = new TextView(this);
        status.setText("ГОТОВ К ПОДКЛЮЧЕНИЮ");
        status.setTextColor(Color.WHITE);
        status.setTextSize(16);
        status.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(-1, -2);
        statusLp.topMargin = dp(12);
        status.setGravity(Gravity.CENTER);
        panel.addView(status, statusLp);

        TextView hint = new TextView(this);
        hint.setText("Работает через Wi-Fi и мобильную сеть LTE / 4G / 5G");
        hint.setTextColor(Color.LTGRAY);
        hint.setTextSize(12);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(-1, -2);
        hintLp.topMargin = dp(8);
        panel.addView(hint, hintLp);

        TextView configTitle = new TextView(this);
        configTitle.setText("КОНФИГУРАЦИЯ СЕРВЕРА");
        configTitle.setTextColor(Color.WHITE);
        configTitle.setTextSize(12);
        configTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(-1, -2);
        titleLp.topMargin = dp(26);
        page.addView(configTitle, titleLp);

        configInput = new EditText(this);
        configInput.setHint("[Interface] и [Peer] — вставь сюда свой WireGuard .conf");
        configInput.setHintTextColor(Color.rgb(126, 143, 166));
        configInput.setTextColor(Color.WHITE);
        configInput.setTextSize(12);
        configInput.setGravity(Gravity.TOP | Gravity.START);
        configInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        configInput.setMinLines(8);
        configInput.setPadding(dp(14), dp(14), dp(14), dp(14));
        configInput.setBackground(round(Color.rgb(13, 20, 35), 16, Color.rgb(43, 61, 86)));
        LinearLayout.LayoutParams editLp = new LinearLayout.LayoutParams(-1, -2);
        editLp.topMargin = dp(10);
        page.addView(configInput, editLp);

        connectButton = makeButton("ПОДКЛЮЧИТЬСЯ", true);
        LinearLayout.LayoutParams connectLp = new LinearLayout.LayoutParams(-1, dp(54));
        connectLp.topMargin = dp(18);
        page.addView(connectButton, connectLp);
        connectButton.setOnClickListener(v -> requestConnect());

        Button disconnect = makeButton("ОТКЛЮЧИТЬСЯ", false);
        LinearLayout.LayoutParams disconnectLp = new LinearLayout.LayoutParams(-1, dp(50));
        disconnectLp.topMargin = dp(10);
        page.addView(disconnect, disconnectLp);
        disconnect.setOnClickListener(v -> disconnect());

        TextView note = new TextView(this);
        note.setText("Нужен собственный WireGuard-сервер и его .conf-файл. Приложение не содержит готового сервера и не обещает обход ограничений сторонних аккаунтов. Не публикуй конфигурацию: в ней есть приватный ключ.");
        note.setTextColor(Color.rgb(147, 161, 181));
        note.setTextSize(11);
        note.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(-1, -2);
        noteLp.topMargin = dp(18);
        page.addView(note, noteLp);

        setContentView(scroll);
    }

    private void requestConnect() {
        String raw = configInput.getText().toString().trim();
        if (raw.isEmpty()) {
            Toast.makeText(this, "Сначала добавь конфигурацию WireGuard", Toast.LENGTH_LONG).show();
            return;
        }
        getPreferences(MODE_PRIVATE).edit().putString("wg_config", raw).apply();
        Intent permission = android.net.VpnService.prepare(this);
        if (permission != null) {
            waitingForPermission = true;
            startActivityForResult(permission, VPN_REQUEST);
        } else {
            startTunnel(raw);
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST && waitingForPermission) {
            waitingForPermission = false;
            if (resultCode == RESULT_OK) startTunnel(configInput.getText().toString().trim());
            else Toast.makeText(this, "Разрешение VPN не выдано", Toast.LENGTH_LONG).show();
        }
    }

    private void startTunnel(String raw) {
        connectButton.setEnabled(false);
        showStatus("ПОДКЛЮЧАЕМСЯ…", false);
        executor.execute(() -> {
            try {
                Config config = Config.parse(new BufferedReader(new StringReader(raw)));
                backend.setState(tunnel, Tunnel.State.UP, config);
                runOnUiThread(() -> {
                    connectButton.setEnabled(true);
                    showStatus("ЗАЩИЩЁННОЕ ПОДКЛЮЧЕНИЕ", true);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    connectButton.setEnabled(true);
                    showStatus("НЕ УДАЛОСЬ ПОДКЛЮЧИТЬСЯ", false);
                    Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void disconnect() {
        executor.execute(() -> {
            try {
                backend.setState(tunnel, Tunnel.State.DOWN, null);
                runOnUiThread(() -> showStatus("НЕ ПОДКЛЮЧЕНО", false));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Ошибка отключения: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        });
    }

    private void showStatus(String text, boolean connected) {
        status.setText(text);
        status.setTextColor(connected ? Color.rgb(91, 220, 207) : Color.WHITE);
    }

    private Button makeButton(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(13);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(primary ? Color.rgb(7, 18, 30) : Color.WHITE);
        b.setAllCaps(false);
        b.setBackground(round(primary ? Color.rgb(91, 220, 207) : Color.rgb(25, 38, 60),
                16, primary ? Color.rgb(91, 220, 207) : Color.rgb(54, 75, 102)));
        return b;
    }

    private GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), stroke);
        return d;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
