package com.example.bigdure;

import android.content.Intent;
import android.net.VpnService;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;

/**
 * Corta apenas o tráfego do Roblox (com.roblox.client).
 * Os outros aplicativos continuam com internet normal.
 *
 * Correção do bug do APK anterior: o comando de VOLTAR é tratado dentro do
 * próprio serviço (ação STOP), que fecha a interface VPN na hora e avisa a UI.
 */
public class TimeStopVpnService extends VpnService {

    public static final String ACTION_STOP = "com.example.bigdure.STOP";
    public static volatile boolean running = false;
    public static volatile String lastError = null;

    private static ParcelFileDescriptor vpnInterface = null;

    public static boolean isRunning() {
        return running;
    }

    public static void release() {
        running = false;
        if (vpnInterface != null) {
            try {
                vpnInterface.close();
            } catch (Exception ignored) {
            }
            vpnInterface = null;
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            release();
            stopSelf();
            return START_NOT_STICKY;
        }

        if (vpnInterface != null) {
            running = true;
            return START_STICKY;
        }

        lastError = null;
        Builder builder = new Builder()
                .setSession("ZA WARUDO BIGDURE")
                .addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("8.8.8.8");

        try {
            builder.addAllowedApplication("com.roblox.client");
        } catch (Exception e) {
            lastError = "Roblox não encontrado neste aparelho";
            running = false;
            stopSelf();
            return START_NOT_STICKY;
        }

        try {
            vpnInterface = builder.establish();
            running = vpnInterface != null;
        } catch (Exception e) {
            lastError = "Permissão VPN negada";
            running = false;
        }

        if (!running) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
