package com.gotoubun;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

public class Launcher {

    private static final String TAG = "Launcher";
    private static final String PREFS_NAME = "codm_cheat_prefs";
    
    private static SharedPreferences m_Prefs;
    private static boolean m_IsInitialized = false;
    private static Context m_AppContext;

    static {
        System.loadLibrary("nino");
    }

    /**
     * Inicializa o Launcher.
     * Deve ser chamado uma única vez, idealmente no onCreate do MainActivity.
     */
    public static void Init(Context context) {
        if (m_IsInitialized) {
            Log.w(TAG, "Launcher já inicializado.");
            return;
        }

        m_AppContext = context.getApplicationContext();
        m_Prefs = m_AppContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        
        // Chama o método nativo para inicializar o motor C++
        nativeInit(m_AppContext);
        
        m_IsInitialized = true;
        Log.i(TAG, "Launcher inicializado com sucesso.");
    }

    /**
     * Verifica se o Launcher está inicializado.
     */
    public static boolean isInitialized() {
        return m_IsInitialized;
    }

    /**
     * Verifica se todas as permissões necessárias estão concedidas.
     */
    public static boolean hasRequiredPermissions() {
        // Verifica permissão de Overlay
        if (!Settings.canDrawOverlays(m_AppContext)) {
            return false;
        }
        
        // Verifica permissão de Notificações (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // A verificação de permissão de notificação é feita via Activity,
            // mas aqui podemos assumir que foi pedida no MainActivity
        }
        
        return true;
    }

    /**
     * Pede as permissões necessárias.
     */
    public static void requestPermissions(Activity activity) {
        // Pede permissão de Overlay
        if (!Settings.canDrawOverlays(m_AppContext)) {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + m_AppContext.getPackageName())
            );
            activity.startActivity(intent);
            return;
        }
        
        // Pede permissão de Notificações (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // O pedido de permissão de notificação deve ser feito via Activity
            // Este método é apenas para Overlay
        }
    }

    /**
     * Inicia o serviço flutuante.
     */
    public static void startFloatingService() {
        if (!m_IsInitialized) {
            Log.e(TAG, "Launcher não inicializado. Chame Init() primeiro.");
            return;
        }
        
        if (!hasRequiredPermissions()) {
            Log.e(TAG, "Permissões insuficientes para iniciar o serviço.");
            return;
        }
        
        Intent i = new Intent(m_AppContext, Floating.class);
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            m_AppContext.startForegroundService(i);
        } else {
            m_AppContext.startService(i);
        }
        
        Log.i(TAG, "Serviço Floating iniciado.");
    }

    /**
     * Salva uma configuração.
     */
    public static void saveString(String key, String value) {
        if (m_Prefs == null) {
            Init(m_AppContext);
        }
        m_Prefs.edit().putString(key, value).apply();
    }

    /**
     * Carrega uma configuração.
     */
    public static String loadString(String key, String defaultValue) {
        if (m_Prefs == null) {
            Init(m_AppContext);
        }
        return m_Prefs.getString(key, defaultValue);
    }

    // Método nativo (renomeado para evitar colisão)
    private static native void nativeInit(Context context);
}
