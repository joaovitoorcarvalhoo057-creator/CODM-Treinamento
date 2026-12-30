package com.gotoubun;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final String TAG = "MainActivity";
    private static final String[] PERMISSIONS_STORAGE = {
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE"
    };
    private static final String PERMISSION_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS";

    static {
        // Carrega a biblioteca nativa (Tools.cpp)
        System.loadLibrary("nino");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 1. Verifica e pede permissões de runtime
        checkAndRequestPermissions();
        
        // 2. Verifica permissão de Overlay
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission();
        } else {
            // 3. Se tem permissão, inicializa o Launcher e inicia o serviço
            initAndStartService();
        }
    }

    private void checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // Pede permissões de storage
            requestPermissions(PERMISSIONS_STORAGE, 100);
            
            // Pede permissão de notificações (Android 13+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestPermissions(new String[]{PERMISSION_NOTIFICATIONS}, 101);
            }
        }
    }

    private void requestOverlayPermission() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
        startActivity(intent);
        Toast.makeText(this, "Ative a permissão para exibir janelas sobre outras apps e volte.", Toast.LENGTH_LONG).show();
    }

    private void initAndStartService() {
        // Chama o método nativo/Java do seu Launcher
        // Assumindo que Launcher.Init faz a configuração inicial da UI
        Launcher.Init(this);
        
        // Inicia o serviço flutuante
        startFloatingService();
    }

    private void startFloatingService() {
        Intent serviceIntent = new Intent(this, Floating.class);
        
        // No Android 8+, serviços devem ser iniciados como foreground
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        
        Log.i(TAG, "Serviço Floating iniciado.");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        // Verifica se o usuário concedeu as permissões
        boolean allGranted = true;
        for (int result : grantResults) {
            if (result != PackageManager.PERMISSION_GRANTED) {
                allGranted = false;
                break;
            }
        }
        
        if (allGranted) {
            // Se todas as permissões foram concedidas, verifica o overlay novamente
            if (Settings.canDrawOverlays(this)) {
                initAndStartService();
            } else {
                requestOverlayPermission();
            }
        } else {
            Toast.makeText(this, "Algumas permissões foram negadas. O cheat pode não funcionar corretamente.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Se o usuário voltou das configurações de overlay, tenta iniciar novamente
        if (Settings.canDrawOverlays(this)) {
            if (Launcher.isInitialized()) {
                // Se já inicializado, apenas garante que o serviço está rodando
                if (!isServiceRunning()) {
                    startFloatingService();
                }
            } else {
                initAndStartService();
            }
        }
    }

    private boolean isServiceRunning() {
        // Verifica se o serviço está rodando
        // Implementação simplificada
        return false; // Substitua por uma verificação real se necessário
    }
}
