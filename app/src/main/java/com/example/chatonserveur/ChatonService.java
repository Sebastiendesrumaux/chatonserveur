package com.example.chatonserveur;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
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
import android.os.PowerManager;

public class ChatonService extends Service {
    private ServerSocket serverSocket;
    private boolean isRunning = true;
    
    // --- Configuration des timers ---
    // Watchdog (Petit son) : 8 minutes
    private long countdownDuration = 1000 * 60 * 53; 
    // Sécurité Albert-Punk (Mise en veille) : 60 minutes
    private long countdownVeille = 1000 * 60 * 60; 
	private boolean one=true;
    private final Handler watchdogHandler = new Handler(Looper.getMainLooper());
    
    // Les Runnables pour les actions différées
    private final Runnable watchdogRunnable = this::jouerPetitSon;
    private final Runnable veilleRunnable = this::miseEnVeille;

    private DevicePolicyManager dpm;
    private ComponentName adminComponent;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Initialisation du gestionnaire de verrouillage
        dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        adminComponent = new ComponentName(this, AdminReceiver.class);

        // Configuration de la notification obligatoire (Foreground Service)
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

        // Lancement immédiat du compte à rebours de sécurité au démarrage
        resetWatchdog();

        // Serveur d'écoute (Thread séparé pour ne pas bloquer l'UI)
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(65432);
                while (isRunning) {
                    Socket client = serverSocket.accept();
                    
                    // Action lors du Ping : son + réinitialisation de TOUS les chronos
                    jouerPetitSon();
                    // On repousse le son de 8 min ET la veille de 60 min
                    resetWatchdog();
                    
                    client.close();
                }
            } catch (Exception e) {
                if (isRunning) e.printStackTrace();
            }
        }).start();

        return START_STICKY;
    }

    /**
     * Réinitialise les deux comptes à rebours : 
     * le rappel sonore (8 min) et la mise en veille forcée (60 min).
     */
    private void resetWatchdog() {
        // Annule les exécutions précédentes
        watchdogHandler.removeCallbacks(watchdogRunnable);
        watchdogHandler.removeCallbacks(veilleRunnable);

        // Planifie les nouvelles échéances
        watchdogHandler.postDelayed(watchdogRunnable, countdownDuration); 
        if (one) watchdogHandler.postDelayed(veilleRunnable, countdownVeille);
	//one=false;    
}

    /**
     * Procède au verrouillage immédiat de l'écran (Sécurité Albert-Punk).
     */
    private void miseEnVeille() {
        if (dpm != null && dpm.isAdminActive(adminComponent)) {
            dpm.lockNow();
        }
    }
private void jouerPetitSon() {
    // On récupère le PowerManager pour vérifier l'état de l'écran
    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
    
    // isInteractive() renvoie true si l'écran est allumé (API 20+)
    // Si l'écran est éteint, on sort de la fonction sans rien jouer
    if (pm != null && !pm.isInteractive()) {
        return;
    }

    try {
        // Le son ne se déclenchera que si la condition ci-dessus est fausse (écran allumé)
        MediaPlayer mp = MediaPlayer.create(this, R.raw.cat);
        if (mp != null) {
            mp.start();
            mp.setOnCompletionListener(MediaPlayer::release);
        }
    } catch (Exception e) {
        e.printStackTrace();
    }
}

    private void jouerPetitSon2() {
        try {
            // Joue le fichier res/raw/cat.mp3
            MediaPlayer mp = MediaPlayer.create(this, R.raw.cat);
            if (mp != null) {
                mp.start();
                mp.setOnCompletionListener(MediaPlayer::release);
            }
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
        // Nettoyage des timers pour éviter les fuites mémoire ou actions fantômes
        watchdogHandler.removeCallbacks(watchdogRunnable);
        watchdogHandler.removeCallbacks(veilleRunnable);
        
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        super.onDestroy();
    }
}

