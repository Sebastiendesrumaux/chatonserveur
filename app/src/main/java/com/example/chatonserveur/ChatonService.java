package com.example.chatonserveur;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import java.net.ServerSocket;
import java.net.Socket;

public class ChatonService extends Service {
    private ServerSocket serverSocket;
    private boolean isRunning = true;
    
    // Variable globale paramétrable (en millisecondes)
    private long countdownDuration = 1000*60*8; // Fixé à 5 secondes pour les tests

    private final Handler watchdogHandler = new Handler(Looper.getMainLooper());
    
    // Le minuteur utilise le même son que le ping
    private final Runnable watchdogRunnable = this::jouerPetitSon;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Configuration de la notification obligatoire pour le Foreground Service
        NotificationChannel channel = new NotificationChannel("chaton", "Watchdog", NotificationManager.IMPORTANCE_LOW);
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }

        Notification notification = new Notification.Builder(this, "chaton")
                .setContentTitle("Chaton Serveur Actif")
                .setSmallIcon(android.R.drawable.ic_lock_idle_low_battery)
                .build();
        
        startForeground(1, notification);

        // Serveur d'écoute
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(65432);
                while (isRunning) {
                    Socket client = serverSocket.accept();
                    
                    // Action immédiate lors du ping : son + (re)lancement du chrono
                    jouerPetitSon();
                    resetWatchdog();
                    
                    client.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();

        // Note : Le minuteur n'est PAS lancé ici au démarrage.
        return START_STICKY;
    }

    private void resetWatchdog() {
        // Annule le chrono précédent s'il existe et en lance un nouveau
        watchdogHandler.removeCallbacks(watchdogRunnable);
        watchdogHandler.postDelayed(watchdogRunnable, countdownDuration); 
    }
private void jouerPetitSon() {
    try {
        // Accès direct au fichier dans res/raw/cat.mp3
        MediaPlayer mp = MediaPlayer.create(this, R.raw.cat);
        mp.start();
        mp.setOnCompletionListener(MediaPlayer::release);
    } catch (Exception e) {
        e.printStackTrace();
    }
}

    private void jouerPetitSon2() {
        try {
            Uri notificationUri = Settings.System.DEFAULT_NOTIFICATION_URI;
            MediaPlayer mp = new MediaPlayer();
            mp.setDataSource(this, notificationUri);
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            mp.prepare();
            mp.start();
            mp.setOnCompletionListener(MediaPlayer::release);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        isRunning = false;
        watchdogHandler.removeCallbacks(watchdogRunnable);
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        super.onDestroy();
    }
}

