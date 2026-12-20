package com.example.bigdure;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Painel flutuante (PiP) que fica por cima do Roblox e de todos os apps. */
public class OverlayService extends Service {

    public static volatile boolean active = false;

    private static final String CHANNEL = "bigdure_pip";
    private static final int NOTIF_ID = 771;

    private WindowManager windowManager;
    private View overlay;
    private WindowManager.LayoutParams params;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView robloxClock;
    private TextView minecraftClock;
    private TextView statusText;
    private Button stopBtn;
    private Button resumeBtn;

    private Theme theme;
    private long frozenRoblox = 0;
    private long endTime = 0;

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            SimpleDateFormat f = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
            long now = System.currentTimeMillis();
            if (TimeStopVpnService.running) {
                if (frozenRoblox == 0) frozenRoblox = now;
                robloxClock.setText(new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(frozenRoblox)));
                statusText.setText("✓ Detectado: Roblox\n✓ Pronto • tempo parado");
            } else {
                frozenRoblox = 0;
                robloxClock.setText(f.format(new Date(now)));
                statusText.setText("✓ Detectado: Roblox\n✓ Pronto • 3 até o extra");
            }
            minecraftClock.setText(f.format(new Date(now)));
            handler.postDelayed(this, 1000);
        }
    };

    private final Runnable autoReturn = new Runnable() {
        @Override
        public void run() {
            if (!TimeStopVpnService.running) return;
            if (endTime > 0 && SystemClock.elapsedRealtime() >= endTime) {
                voltar();
                return;
            }
            handler.postDelayed(this, 100);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }
        active = true;
        SharedPreferences sp = getSharedPreferences("bigdure_prefs", MODE_PRIVATE);
        theme = Theme.ALL[Theme.indexOf(Theme.ALL[sp.getInt("theme", 1) % Theme.ALL.length].key)];

        startForeground(NOTIF_ID, buildNotification());
        buildOverlay();
        handler.post(clockTick);
    }

    private Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(new NotificationChannel(
                        CHANNEL, "BIGDURE PiP", NotificationManager.IMPORTANCE_LOW));
            }
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("BIGDURE flutuante ativo")
                .setContentText("Toque no painel para parar/voltar o tempo")
                .build();
    }

    private void buildOverlay() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 24;
        params.y = 140;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.bg);
        root.setPadding(24, 16, 24, 20);

        TextView title = new TextView(this);
        title.setText("☠ " + theme.title + "    ×");
        title.setTextColor(theme.primary);
        title.setTextSize(17f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setOnTouchListener(new DragListener());
        root.addView(title);

        LinearLayout clocks = new LinearLayout(this);
        clocks.setOrientation(LinearLayout.VERTICAL);
        clocks.setBackgroundColor(theme.card);
        clocks.setPadding(18, 12, 18, 12);

        robloxClock = clockRow(clocks, "ROBLOX", f(true));
        minecraftClock = clockRow(clocks, "MINECRAFT", f(true));
        root.addView(clocks);

        statusText = new TextView(this);
        statusText.setTextColor(theme.success);
        statusText.setTextSize(13f);
        statusText.setPadding(4, 16, 4, 6);
        root.addView(statusText);

        stopBtn = bigButton(theme.stopText, theme.primary, theme.hdr);
        root.addView(stopBtn);
        stopBtn.setOnClickListener(v -> parar(0));

        Button five = bigButton("⏱ ZA WARUDO 5 SEGUNDOS", theme.accent, Color.WHITE);
        root.addView(five);
        five.setOnClickListener(v -> parar(5));

        Button big = bigButton("⏱ BIGDURE • 14 SEGUNDOS", theme.accent, Color.WHITE);
        root.addView(big);
        big.setOnClickListener(v -> parar(14));

        resumeBtn = bigButton(theme.resumeText, theme.primary, theme.hdr);
        root.addView(resumeBtn);
        resumeBtn.setOnClickListener(v -> voltar());

        overlay = root;
        windowManager.addView(overlay, params);
    }

    private String f(boolean seconds) {
        return new SimpleDateFormat(seconds ? "HH:mm:ss" : "HH:mm", Locale.getDefault()).format(new Date());
    }

    private TextView clockRow(LinearLayout parent, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(theme.accent);
        l.setTextSize(15f);
        l.setMinWidth(180);
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(theme.primary);
        v.setTextSize(20f);
        v.setTypeface(null, android.graphics.Typeface.BOLD);
        row.addView(l);
        row.addView(v);
        parent.addView(row);
        return v;
    }

    private Button bigButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(14f);
        b.setBackgroundColor(bg);
        b.setTextColor(fg);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = 10;
        b.setLayoutParams(p);
        return b;
    }

    private void parar(int seconds) {
        startService(new Intent(this, TimeStopVpnService.class));
        if (TimeStopVpnService.running) {
            frozenRoblox = 0;
            if (seconds > 0) {
                endTime = SystemClock.elapsedRealtime() + seconds * 1000L;
                handler.removeCallbacks(autoReturn);
                handler.post(autoReturn);
            } else {
                endTime = 0;
            }
        }
    }

    private void voltar() {
        endTime = 0;
        handler.removeCallbacks(autoReturn);
        Intent stop = new Intent(this, TimeStopVpnService.class);
        stop.setAction(TimeStopVpnService.ACTION_STOP);
        startService(stop);
        TimeStopVpnService.release();
    }

    private final class DragListener implements View.OnTouchListener {
        private int startX, startY;
        private float touchX, touchY;
        private boolean dragging;

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startX = params.x; startY = params.y;
                    touchX = e.getRawX(); touchY = e.getRawY();
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int) (e.getRawX() - touchX);
                    int dy = (int) (e.getRawY() - touchY);
                    if (Math.abs(dx) > 5 || Math.abs(dy) > 5) dragging = true;
                    params.x = startX + dx;
                    params.y = startY + dy;
                    try { windowManager.updateViewLayout(overlay, params); } catch (Exception ignored) {}
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragging && e.getRawX() > params.x + overlay.getWidth() - 90
                            && e.getRawY() < params.y + 60) {
                        stopSelf();
                    }
                    return true;
                default:
                    return false;
            }
        }
    }

    @Override
    public void onDestroy() {
        active = false;
        handler.removeCallbacks(clockTick);
        handler.removeCallbacks(autoReturn);
        if (overlay != null && windowManager != null) {
            try { windowManager.removeView(overlay); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
