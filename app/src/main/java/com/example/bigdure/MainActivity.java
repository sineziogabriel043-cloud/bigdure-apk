package com.example.bigdure;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.net.VpnService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final int REQUEST_VPN = 7;
    private static final int REQUEST_VPN_PIP = 8;
    private static final String PREFS = "bigdure_prefs";
    private static final String KEY_THEME = "theme";
    private static final String KEY_DELAY = "delay";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!TimeStopVpnService.running) return;
            long left = endTime - SystemClock.elapsedRealtime();
            if (left <= 0) {
                voltarTempo(false);
                return;
            }
            statusLabel.setText("⏱ TEMPO PARADO\nVolta em " + (left / 1000 + 1) + "s");
            statusLabel.setTextColor(0xFFFF6B6B);
            handler.postDelayed(this, 100);
        }
    };

    private Theme theme;
    private int delaySec;
    private int pendingSeconds = 0;
    private long endTime = 0;

    private TextView titleLabel;
    private TextView subtitleLabel;
    private TextView statusLabel;
    private Button stopButton;
    private Button resumeButton;
    private Button fiveButton;
    private Button bigButton;
    private Button themeButton;
    private Button emergencyButton;
    private Button delayButton;
    private Button overlayButton;
    private boolean pipWanted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int idx = getSharedPreferences(PREFS, MODE_PRIVATE).getInt(KEY_THEME, 1);
        theme = Theme.ALL[Theme.indexOf(Theme.ALL[idx % Theme.ALL.length].key)];
        delaySec = getSharedPreferences(PREFS, MODE_PRIVATE).getInt(KEY_DELAY, 0);

        buildUi();
        applyTheme();
        handleExtras();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleExtras();
    }

    /** O PiP pede a permissão VPN quando um botão é tocado sem ela. */
    private void handleExtras() {
        Intent i = getIntent();
        if (i == null || !i.getBooleanExtra("need_vpn", false)) return;
        i.removeExtra("need_vpn");
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) startActivityForResult(prepare, REQUEST_VPN);
        else startService(new Intent(this, TimeStopVpnService.class));
    }

    private void buildUi() {
        int pad = 40;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(pad, pad, pad, pad);

        titleLabel = new TextView(this);
        titleLabel.setTextSize(38f);
        titleLabel.setGravity(Gravity.CENTER);
        titleLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(titleLabel, lp());

        subtitleLabel = new TextView(this);
        subtitleLabel.setTextSize(15f);
        subtitleLabel.setGravity(Gravity.CENTER);
        root.addView(subtitleLabel, lp());

        statusLabel = new TextView(this);
        statusLabel.setTextSize(22f);
        statusLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = lp();
        sp.topMargin = 60;
        root.addView(statusLabel, sp);

        stopButton = new Button(this);
        stopButton.setTextSize(17f);
        LinearLayout.LayoutParams bp = lp();
        bp.topMargin = 56;
        root.addView(stopButton, bp);
        stopButton.setOnClickListener(v -> pararTempo(0));

        fiveButton = new Button(this);
        fiveButton.setText("PARAR 5s");
        fiveButton.setTextSize(16f);
        LinearLayout.LayoutParams fp = lp();
        fp.topMargin = 18;
        root.addView(fiveButton, fp);
        fiveButton.setOnClickListener(v -> pararTempo(5));

        bigButton = new Button(this);
        bigButton.setText("BIGDURE • 14s");
        bigButton.setTextSize(16f);
        LinearLayout.LayoutParams gp = lp();
        gp.topMargin = 12;
        root.addView(bigButton, gp);
        bigButton.setOnClickListener(v -> pararTempo(14));

        resumeButton = new Button(this);
        resumeButton.setTextSize(17f);
        LinearLayout.LayoutParams rp = lp();
        rp.topMargin = 18;
        root.addView(resumeButton, rp);
        resumeButton.setOnClickListener(v -> voltarTempo(true));

        themeButton = new Button(this);
        themeButton.setText("🎨 TEMA ▸");
        themeButton.setTextSize(15f);
        LinearLayout.LayoutParams tp = lp();
        tp.topMargin = 28;
        root.addView(themeButton, tp);
        themeButton.setOnClickListener(v -> trocarTema());

        delayButton = new Button(this);
        delayButton.setTextSize(14f);
        LinearLayout.LayoutParams dp = lp();
        dp.topMargin = 10;
        root.addView(delayButton, dp);
        delayButton.setOnClickListener(v -> trocarAtraso());

        overlayButton = new Button(this);
        overlayButton.setText("🪟 BIGDURE FLUTUANTE (PiP)");
        overlayButton.setTextSize(15f);
        LinearLayout.LayoutParams op = lp();
        op.topMargin = 18;
        root.addView(overlayButton, op);
        overlayButton.setOnClickListener(v -> ativarPiP());

        emergencyButton = new Button(this);
        emergencyButton.setText("🛟 LIBERAR INTERNET (EMERGÊNCIA)");
        emergencyButton.setTextSize(13f);
        LinearLayout.LayoutParams ep = lp();
        ep.topMargin = 10;
        root.addView(emergencyButton, ep);
        emergencyButton.setOnClickListener(v -> voltarTempo(true));

        setContentView(root);
    }

    private LinearLayout.LayoutParams lp() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void trocarTema() {
        int i = Theme.indexOf(theme.key);
        theme = Theme.ALL[(i + 1) % Theme.ALL.length];
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(KEY_THEME, Theme.indexOf(theme.key)).apply();
        applyTheme();
        beep(1200);
    }

    private void trocarAtraso() {
        delaySec = delaySec == 0 ? 3 : delaySec == 3 ? 5 : delaySec == 5 ? 10 : 0;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(KEY_DELAY, delaySec).apply();
        updateDelayLabel();
    }

    private void applyTheme() {
        getWindow().getDecorView().setBackgroundColor(theme.bg);
        titleLabel.setText(theme.title);
        titleLabel.setTextColor(theme.primary);
        subtitleLabel.setText(theme.name + "\n" + theme.subtitle);
        subtitleLabel.setTextColor(theme.accent);

        stopButton.setText(theme.stopText);
        resumeButton.setText(theme.resumeText);
        stopButton.setBackgroundColor(theme.primary);
        stopButton.setTextColor(theme.hdr);
        resumeButton.setBackgroundColor(theme.accent);
        resumeButton.setTextColor(0xFFFFFFFF);

        fiveButton.setBackgroundColor(theme.card);
        fiveButton.setTextColor(theme.accent);
        bigButton.setBackgroundColor(theme.card);
        bigButton.setTextColor(theme.primary);
        themeButton.setBackgroundColor(theme.hdr);
        themeButton.setTextColor(theme.primary);
        overlayButton.setBackgroundColor(theme.hdr);
        overlayButton.setTextColor(theme.primary);
        emergencyButton.setBackgroundColor(0xFF3A1010);
        emergencyButton.setTextColor(0xFFFF9B9B);

        updateDelayLabel();
        atualizarStatus();
    }

    private void updateDelayLabel() {
        delayButton.setText("⏳ Atraso antes de parar: " + delaySec + "s  (toque para mudar)");
        delayButton.setBackgroundColor(theme.card);
        delayButton.setTextColor(theme.accent);
    }

    private void pararTempo(final int seconds) {
        pendingSeconds = seconds;
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) {
            startActivityForResult(prepare, REQUEST_VPN);
            return;
        }
        iniciarServico();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_VPN_PIP) {
            if (resultCode == RESULT_OK) startPip();
            return;
        }
        if (requestCode != REQUEST_VPN) return;
        if (resultCode == RESULT_OK) {
            iniciarServico();
        } else {
            TimeStopVpnService.lastError = "Permissão VPN negada";
            atualizarStatus();
        }
    }

    /** Abre o painel flutuante por cima do Roblox e de todos os apps. */
    private void ativarPiP() {
        pipWanted = true;
        if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) {
            startActivityForResult(prepare, REQUEST_VPN_PIP);
            return;
        }
        startPip();
    }

    private void startPip() {
        if (OverlayService.active) return;
        if (!Settings.canDrawOverlays(this)) return;
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) {
            startActivityForResult(prepare, REQUEST_VPN_PIP);
            return;
        }
        startService(new Intent(this, OverlayService.class));
    }

    private void iniciarServico() {
        if (delaySec > 0) {
            statusLabel.setText("Ativando em " + delaySec + "s...");
            statusLabel.setTextColor(theme.accent);
            handler.postDelayed(() -> {
                startService(new Intent(MainActivity.this, TimeStopVpnService.class));
                afterStart();
            }, delaySec * 1000L);
            return;
        }
        startService(new Intent(this, TimeStopVpnService.class));
        afterStart();
    }

    private void afterStart() {
        if (TimeStopVpnService.running) {
            beep(900);
            vibrate();
            if (pendingSeconds > 0) {
                endTime = SystemClock.elapsedRealtime() + pendingSeconds * 1000L;
                handler.removeCallbacks(tick);
                handler.post(tick);
            } else {
                statusLabel.setText("⏱ TEMPO PARADO\n(até você voltar)");
                statusLabel.setTextColor(0xFFFF6B6B);
            }
        } else {
            String e = TimeStopVpnService.lastError;
            statusLabel.setText(e != null ? e : "Não foi possível parar o tempo");
            statusLabel.setTextColor(0xFFFF6B6B);
        }
        pendingSeconds = 0;
    }

    /** Volta SEMPRE: fecha a VPN dentro do serviço e limpa o contador. */
    private void voltarTempo(boolean manual) {
        handler.removeCallbacks(tick);
        endTime = 0;
        Intent stop = new Intent(this, TimeStopVpnService.class);
        stop.setAction(TimeStopVpnService.ACTION_STOP);
        startService(stop);
        TimeStopVpnService.release();
        TimeStopVpnService.lastError = null;
        atualizarStatus();
        if (manual) {
            beep(500);
            vibrate();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pipWanted && Settings.canDrawOverlays(this) && !OverlayService.active) startPip();
        if (TimeStopVpnService.running && endTime > 0) handler.post(tick);
        else atualizarStatus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private void atualizarStatus() {
        if (TimeStopVpnService.running) {
            statusLabel.setText("⏱ TEMPO PARADO\nRoblox sem internet");
            statusLabel.setTextColor(0xFFFF6B6B);
        } else {
            String erro = TimeStopVpnService.lastError;
            if (erro != null) {
                statusLabel.setText(erro);
                statusLabel.setTextColor(0xFFFF6B6B);
            } else {
                statusLabel.setText("Tempo normal ✓");
                statusLabel.setTextColor(theme.success);
            }
        }
    }

    private void beep(int freq) {
        try {
            ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 60);
            tg.startTone(freq, 150);
            handler.postDelayed(() -> tg.release(), 400);
        } catch (Exception ignored) {
        }
    }

    private void vibrate() {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(120);
            }
        } catch (Exception ignored) {
        }
    }
}
