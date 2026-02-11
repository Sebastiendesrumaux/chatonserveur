package com.example.chatonserveur;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // On lance le service immortel
        Intent serviceIntent = new Intent(this, ChatonService.class);
        startForegroundService(serviceIntent);
        finish(); // L'activité se ferme, mais le service reste !
    }
}

