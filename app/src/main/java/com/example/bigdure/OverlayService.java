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
import android.graphics.drawable.GradientDrawable;
import android.net.VpnService;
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

/** Painel flutuante (PiP) sobre o Roblox: relógios, botões e modo minimizado. */
public class OverlayService extends Service {

    public static volatile boolean active = false;

    private static final String CHANNEL = "bigdure_pip";
    private static final int NOTIF_ID = 771;

    private WindowManager windowManager;
    private WindowManager.LayoutParams params;
    private View currentView;
    private View fullView;
    private View bubbleView;
    private boolean minimized = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView robloxClock;
    private TextView minecraftClock;
    private TextView statusText;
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
                if (robloxClock != null) {
                    robloxClock.setText(new SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                            .format(new Date(frozenRoblox)));
                }
                if (statusText != null) statusText.setText("✓ Detectado: Roblox\n✓ Tempo parado");
            } else {
                frozenRoblox = 0;
                if (robloxClock != null) robloxClock.setText(f.format(new Date(now)));
                if (statusText != null) statusText.setText("✓ Detectado: Roblox\n✓ Pronto • tempo fluindo");
            }
            if (minecraftClock != null) minecraftClock.setText(f.format(new Date(now)));
            handler.postDelayed(this, 1000);
        }
    };

    /** Volta automática: checa sempre, mesmo se o app estiver em segundo plano. */
    private final Runnable autoReturn = new Runnable() {
        @Override
        public void run() {
            if (endTime <= 0) return;
            if (SystemClock.elapsedRealtime() >= endTime) {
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
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 24;
        params.y = 140;

        buildFullView();
        setView(fullView);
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

    private void setView(View v) {
        if (currentView != null) {
            try { windowManager.removeView(currentView); } catch (Exception ignored) {}
        }
        currentView = v;
        try { windowManager.addView(v, params); } catch (Exception ignored) {}
    }

    private void buildFullView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.bg);
        root.setPadding(24, 16, 24, 20);

        TextView title = new TextView(this);
        title.setText("☠ " + theme.title + "    ×");
        title.setTextColor(theme.primary);
        title.setTextSize(17f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setOnTouchListener(new DragListener(false));
        root.addView(title);

        LinearLayout clocks = new LinearLayout(this);
        clocks.setOrientation(LinearLayout.VERTICAL);
        clocks.setBackgroundColor(theme.card);
        clocks.setPadding(18, 12, 18, 12);
        robloxClock = clockRow(clocks, "ROBLOX", nowString());
        minecraftClock = clockRow(clocks, "MINECRAFT", nowString());
        root.addView(clocks);

        statusText = new TextView(this);
        statusText.setTextColor(theme.success);
        statusText.setTextSize(13f);
        statusText.setPadding(4, 16, 4, 6);
        root.addView(statusText);

        Button stop = bigButton(theme.stopText, theme.primary, theme.hdr);
        root.addView(stop);
        stop.setOnClickListener(v -> parar(0));

        Button five = bigButton("⏱ ZA WARUDO 5 SEGUNDOS", theme.accent, Color.WHITE);
        root.addView(five);
        five.setOnClickListener(v -> parar(5));

        Button big = bigButton("⏱ BIGDURE • 14 SEGUNDOS", theme.accent, Color.WHITE);
        root.addView(big);
        big.setOnClickListener(v -> parar(14));

        Button resume = bigButton(theme.resumeText, theme.primary, theme.hdr);
        root.addView(resume);
        resume.setOnClickListener(v -> voltar());

        fullView = root;
    }

    private String nowString() {
        return new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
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

    /** Botões do PiP: garantem permissão VPN antes de iniciar. */
    private void parar(int seconds) {
        if (VpnService.prepare(this) != null) {
            Intent i = new Intent(this, MainActivity.class);
            i.putExtra("need_vpn", true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            if (statusText != null) statusText.setText("Permita a VPN e toque de novo");
            return;
        }
        try {
            startService(new Intent(this, TimeStopVpnService.class));
        } catch (Exception e) {
            if (statusText != null) statusText.setText("Erro ao iniciar: " + e.getMessage());
            return;
        }
        if (TimeStopVpnService.running) {
            frozenRoblox = 0;
            endTime = seconds > 0 ? SystemClock.elapsedRealtime() + seconds * 1000L : 0;
            handler.removeCallbacks(autoReturn);
            if (seconds > 0) handler.post(autoReturn);
            if (statusText != null) {
                statusText.setText(seconds > 0
                        ? "✓ Tempo parado • volta em " + seconds + "s"
                        : "✓ Tempo parado");
            }
        } else {
            String err = TimeStopVpnService.lastError;
            if (statusText != null) statusText.setText(err != null ? err : "Falha ao parar");
        }
    }

    private void voltar() {
        endTime = 0;
        handler.removeCallbacks(autoReturn);
        try {
            Intent stop = new Intent(this, TimeStopVpnService.class);
            stop.setAction(TimeStopVpnService.ACTION_STOP);
            startService(stop);
        } catch (Exception ignored) {
        }
        TimeStopVpnService.release();
        if (statusText != null) statusText.setText("✓ Tempo normal — tempo fluindo");
    }

    /** X: minimiza para um badge circular pequeno; toque nele restaura o painel. */
    private void minimize() {
        if (minimized) return;
        minimized = true;
        String label = theme.title.length() <= 4 ? theme.title : theme.title.substring(0, 3);

        TextView badge = new TextView(this);
        badge.setText(label);
        badge.setTextColor(theme.primary);
        badge.setTextSize(20f);
        badge.setTypeface(null, android.graphics.Typeface.BOLD);
        badge.setGravity(Gravity.CENTER);
        int size = dp(88);
        badge.setWidth(size);
        badge.setHeight(size);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(theme.bg);
        g.setStroke(Math.max(3, dp(4)), theme.primary);
        badge.setBackground(g);
        badge.setOnTouchListener(new DragListener(true));
        bubbleView = badge;
        setView(bubbleView);
    }

    private void restore() {
        if (!minimized) return;
        minimized = false;
        setView(fullView);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private final class DragListener implements View.OnTouchListener {
        private final boolean bubble;
        private int startX, startY;
        private float touchX, touchY;
        private boolean dragging;

        DragListener(boolean bubble) { this.bubble = bubble; }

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
                    try { windowManager.updateViewLayout(currentView, params); } catch (Exception ignored) {}
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragging) {
                        if (bubble) restore();
                        else if (e.getRawX() > params.x + currentView.getWidth() - 90
                                && e.getRawY() < params.y + 60) {
                            minimize();
                        }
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
        endTime = 0;
        handler.removeCallbacks(clockTick);
        handler.removeCallbacks(autoReturn);
        if (currentView != null && windowManager != null) {
            try { windowManager.removeView(currentView); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
