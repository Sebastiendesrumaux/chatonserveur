package com.example.chatonserveur;
import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class MainActivity extends Activity {
   private DevicePolicyManager devicePolicyManager;
    private ComponentName adminComponent;
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

	devicePolicyManager = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        adminComponent = new ComponentName(this, AdminReceiver.class);

        // Étape 1 : Demander à l'utilisateur d'activer les droits d'administration
        if (!devicePolicyManager.isAdminActive(adminComponent)) {
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent);
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Cette application a besoin de verrouiller l'écran.");
            startActivity(intent);
	}
        // On lance le service immortel
        Intent serviceIntent = new Intent(this, ChatonService.class);
        startForegroundService(serviceIntent);
        finish(); // L'activité se ferme, mais le service reste !
    }

}

