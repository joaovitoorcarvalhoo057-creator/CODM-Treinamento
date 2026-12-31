package com.gotoubun;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import java.util.Random;

public class Floating extends Service {

    static {
        System.loadLibrary("nino");
    }

    // --- CONSTANTES E ESTADO ---
    private static final int NOTIFICATION_ID = 1001;
    private static final String CHANNEL_ID = "floating_service_channel";
    
    private WindowManager windowManager;
    private Point screenSize = new Point();
    private int screenWidth, screenHeight;
    private float density;
    private int overlayType;

    // UI Elements
    private RelativeLayout iconLayout;
    private ImageView iconImg;
    private LinearLayout mainLayout;
    private TextView textTitle;
    private CanvasView canvasLayout;

    // Layout Params
    private WindowManager.LayoutParams iconLayoutParams;
    private WindowManager.LayoutParams mainLayoutParams;
    private WindowManager.LayoutParams canvasLayoutParams;

    // Config
    private SharedPreferences configPrefs;
    private String M_RAND_TITLE = "CODM MIRA PRO";
    
    // UI Constants (DP)
    private final int layoutWidth = 350; 
    private final int layoutHeight = 250;
    private final int iconSize = 48;

    // Threads & Handler
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Thread mUpdateThread;
    private volatile boolean isRunning = false;
    private final long sleepTime = 16; // ~60 FPS

    // Base64 Icon (Padrão simples, substitua pelo seu se necessário)
    private static final String ICON_BASE64 = "iVBORw0KGgoAAAANSUhEUgAAALUAAAC1CAYAAAAZU76pAAAgAElEQVR4nOy9CZhk51UleP63xx6REblnZda+SlXaF0uyJG+yJcsGYwPGGLptMHsPNAOYxbQ/umEYxmBoA83wNdgGhsYLnpZlYxvJsvZdKpWqSrVX5b7HHvH297/57n2RWSWbxjQjtapK9fsLVyqXWN677777n3vOubi0Lq2LbYlX+vPEcfwKPyEA1wc0A4Hu4ZM/9/MDc08+/QvXf/C9f/ZDP/LjU0gXAU1DKACNfl9IeIgQyxiWNABNrr0xQAggVpLnXHtor+zbvbT+dUuIVy4UlfP9HEQUhykFUCLo0sRPfuw3l0f7Ml3r8185/afvee+9X/mrz7wBngtN9IKUDlAsYSoaEAYIIREiQiREEscCkAIIESMUr/AFeGmdF+v8z9QAfEjEsYAZCrh6jPknvp46+dHfO7TByG+eimLc352/b89Hfuj33v2hf3t/XlrQYhNQFPgKYKy/L0DGoBzOgZ18cgHzFX+3l9a/Zr2Smfr8D+qwAyDLX9ZCD32mCUgfj/z3v90y81t/9NiNIyODtuNh2rOxH97J0bvf/sd3/8zP/Xkq2+9YQgVCCaEq33lPiiWXKhCX6o/zYb2ugtqDA1Om4Hgx1FQMI+zVxDrw1T/7vautz37hWztK5ZzuBfCFjuNtG0dCLO16/3v+7MYPv/+P0qViPYaCEAp8KaEoCiyoXKJQeQL9Uq4+H9brKqjbFL8yhFAAM5Jw/BimZkIJAC/t4ZHf+u3bWw8+/LV9qmIaoQ+HNoJmAVU3xJHF2c7i3pG/vPEtb/3E9e+4ayY9vhERdPgQMKBCfUXf6aX1/2e9vsoPD4AZAG4HsVVAGwpMSEgESEkTLSXEQ7/0az86vP/5T6ecFSF1ATXS0WfmIcMIK2kDU92Oe8zzP+uPjf353jvuev6md9yJvpFRyABQLiXq82K9voL6uyyKecVu42//7Yd/9LqO+5fSriuuGsOMNQg3wmrOhWWlUWiESIcC+2uLs5O68qWBG2/6wra73/nY5ttui3OZIhSoUKjEjnqYkAKEcQAtEIBKeGGCnqwdMCppaNMpuLAB/0T28EH6b36eAIjNGIJQljhGHEcQVOfTPYJQmAhQLt0ueF0K6nNXFANqjM7CDP7bT/3sL7zJjf5A8duYbNSwZ9PlaHeXIToufBFDZk0IGSMjMphvOJh17GOrEn+HbaOf33jXm1665p3vRGVwDFFAiAsQ6xrSMoG2gx5iqMQJtL12Dhj+Ru+HUiKUESJVQFWTUFeh9A6yXD8+URRDUTQCaC6t3roU1C9bHiBNuApQnz2B+378J3/";

    // --- NATIVE METHODS ---
    private native void onSendConfig(String s, String v);
    public static native void onCanvasDraw(Canvas canvas, int w, int h, float d);
    static native void Switch(int i, boolean jboolean1);
    native String Title();

    @Override
    public void onCreate() {
        super.onCreate();
        initWindowManager();
        initConfig();
        createCanvas();
        createIcon();
        createLayout();
        startUpdateThreads();
    }

    private void initWindowManager() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (windowManager == null) throw new IllegalStateException("WindowManager não disponível");

        Display display = windowManager.getDefaultDisplay();
        display.getRealSize(screenSize);
        screenWidth = screenSize.x;
        screenHeight = screenSize.y;
        density = getResources().getDisplayMetrics().density;

        overlayType = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ?
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY;
    }

    private void initConfig() {
        configPrefs = getSharedPreferences("config", MODE_PRIVATE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForeground(NOTIFICATION_ID, createNotification());
        }
        return START_STICKY;
    }

    private Notification createNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notificationManager != null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "MIRA PRO Service", NotificationManager.IMPORTANCE_LOW);
            notificationManager.createNotificationChannel(channel);
        }

        Notification.Builder builder = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ?
                new Notification.Builder(this, CHANNEL_ID) :
                new Notification.Builder(this);

        return builder
                .setContentTitle("MIRA PRO Ativo")
                .setContentText("Monitorando memória e renderizando overlay...")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        isRunning = false;
        if (mUpdateThread != null) mUpdateThread.interrupt();
        
        removeViewSafely(iconLayout);
        removeViewSafely(mainLayout);
        removeViewSafely(canvasLayout);
        
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void removeViewSafely(View view) {
        if (view != null && windowManager != null) {
            try {
                windowManager.removeView(view);
            } catch (IllegalArgumentException e) {
                // Ignore
            }
        }
    }

    // --- THREADS ---
    private void startUpdateThreads() {
        isRunning = true;
        mUpdateThread = new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
            while (isRunning && !Thread.currentThread().isInterrupted()) {
                try {
                    long t1 = System.currentTimeMillis();
                    
                    // Verificação de rotação/tela (1x/seg)
                    if (t1 % 1000 < sleepTime) {
                        Display display = windowManager.getDefaultDisplay();
                        Point size = new Point();
                        display.getRealSize(size);
                        if (screenWidth != size.x || screenHeight != size.y) {
                            screenWidth = size.x;
                            screenHeight = size.y;
                            mainHandler.sendEmptyMessage(0);
                        }
                    }

                    // Atualização de título visual (efeito glitch)
                    mainHandler.sendEmptyMessage(1);

                    long td = System.currentTimeMillis() - t1;
                    long delay = sleepTime - td;
                    if (delay > 0) Thread.sleep(delay);
                } catch (InterruptedException e) {
                    break;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }, "LogicUpdater");
        mUpdateThread.start();
    }

    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            if (msg.what == 1) updateTitleVisual();
        }
    };

    private void updateTitleVisual() {
        try {
            String title = Title();
            if (title != null && !title.isEmpty() && textTitle != null) {
                // Efeito de aleatoriedade sutil no título
                Random random = new Random();
                char[] newTitle = title.toCharArray();
                if (newTitle.length > 0) {
                    int randIdx = random.nextInt(newTitle.length);
                    newTitle[randIdx] = (char) (random.nextInt(26) + 'A');
                    textTitle.setText(String.valueOf(newTitle));
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    // --- UI CREATION ---
    private void createCanvas() {
        canvasLayoutParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                0, 0,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_FULLSCREEN,
                PixelFormat.RGBA_8888);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            canvasLayoutParams.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;

        canvasLayoutParams.gravity = Gravity.TOP | Gravity.START;
        canvasLayoutParams.x = 0;
        canvasLayoutParams.y = 0;

        canvasLayout = new CanvasView(this);
        windowManager.addView(canvasLayout, canvasLayoutParams);
    }

    private class CanvasView extends View {
        public CanvasView(Context context) {
            super(context);
        }
        
        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            try {
                onCanvasDraw(canvas, screenWidth, screenHeight, density);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    private void createIcon() {
        iconLayout = new RelativeLayout(this);
        RelativeLayout.LayoutParams iconParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        iconLayout.setLayoutParams(iconParams);

        iconImg = new ImageView(this);
        ViewGroup.LayoutParams iconImgParams = new ViewGroup.LayoutParams(
                convertSizeToDp(iconSize),
                convertSizeToDp(iconSize));
        iconImg.setLayoutParams(iconImgParams);

        try {
            byte[] decodedString = Base64.decode(ICON_BASE64, Base64.DEFAULT);
            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
            if (decodedByte != null) {
                iconImg.setImageBitmap(decodedByte);
            } else {
                // Fallback: fundo vermelho se falhar
                iconImg.setBackgroundColor(Color.RED);
            }
        } catch (Exception e) {
            iconImg.setBackgroundColor(Color.RED);
            e.printStackTrace();
        }
iconLayout.addView(iconImg);

// Touch Listener para arrastar o ícone    
iconLayout.setOnTouchListener(new View.OnTouchListener() {    
    private int initialX, initialY;    
    private float initialTouchX, initialTouchY;    

    @Override    
    public boolean onTouch(View v, MotionEvent event) {    
        switch (event.getAction()) {    
            case MotionEvent.ACTION_DOWN:    
                initialX = iconLayoutParams.x;    
                initialY = iconLayoutParams.y;    
                initialTouchX = event.getRawX();    
                initialTouchY = event.getRawY();    
                return true;    
            case MotionEvent.ACTION_MOVE:    
                float dx = event.getRawX() - initialTouchX;    
                float dy = event.getRawY() - initialTouchY;    
                iconLayoutParams.x = initialX + (int) dx;    
                iconLayoutParams.y = initialY + (int) dy;    
                try {    
                    windowManager.updateViewLayout(iconLayout, iconLayoutParams);    
                } catch (Exception e) {    
                    e.printStackTrace();    
                }    
                return true;    
            case MotionEvent.ACTION_UP:    
                toggleMenuVisibility();    
                return true;    
        }    
        return false;    
    }    
});    

iconLayoutParams = new WindowManager.LayoutParams(    
        ViewGroup.LayoutParams.WRAP_CONTENT,    
        ViewGroup.LayoutParams.WRAP_CONTENT,    
        0, 0,    
        overlayType,    
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,    
        PixelFormat.TRANSLUCENT);    
iconLayoutParams.gravity = Gravity.TOP | Gravity.START;    
iconLayoutParams.x = 0;    
iconLayoutParams.y = 0;    

windowManager.addView(iconLayout, iconLayoutParams);

}

private void createLayout() {
mainLayoutParams = new WindowManager.LayoutParams(
convertSizeToDp(layoutWidth),
convertSizeToDp(layoutHeight),
0, 0,
overlayType,
WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
PixelFormat.TRANSLUCENT);
mainLayoutParams.gravity = Gravity.TOP | Gravity.START;
mainLayoutParams.x = convertSizeToDp(iconSize);
mainLayoutParams.y = convertSizeToDp(iconSize);

mainLayout = new LinearLayout(this);    
mainLayout.setOrientation(LinearLayout.VERTICAL);    
mainLayout.setBackgroundColor(Color.TRANSPARENT);    
    
// Título    
textTitle = new TextView(this);    
textTitle.setText(M_RAND_TITLE);    
textTitle.setTextColor(Color.WHITE);    
textTitle.setTextSize(16);    
textTitle.setTypeface(Typeface.DEFAULT_BOLD);    
LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(    
        ViewGroup.LayoutParams.WRAP_CONTENT,    
        ViewGroup.LayoutParams.WRAP_CONTENT);    
titleParams.setMargins(10, 10, 10, 10);    
textTitle.setLayoutParams(titleParams);    
mainLayout.addView(textTitle);    

// Placeholder para conteúdo (Aim, Settings, etc.)    
// Aqui você pode adicionar mais views conforme necessário    
TextView placeholder = new TextView(this);    
placeholder.setText("Módulo Ativo");    
placeholder.setTextColor(Color.WHITE);    
placeholder.setPadding(20, 20, 20, 20);    
mainLayout.addView(placeholder);    

// Botão de Fechar    
Button btnClose = new Button(this);    
btnClose.setText("Fechar");    
btnClose.setOnClickListener(v -> stopSelf());    
LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(    
        ViewGroup.LayoutParams.MATCH_PARENT,    
        ViewGroup.LayoutParams.WRAP_CONTENT);    
closeParams.setMargins(10, 10, 10, 10);    
btnClose.setLayoutParams(closeParams);    
mainLayout.addView(btnClose);    

mainLayout.setVisibility(View.GONE); // Começa oculto    
windowManager.addView(mainLayout, mainLayoutParams);

}

private void toggleMenuVisibility() {
if (mainLayout != null) {
if (mainLayout.getVisibility() == View.VISIBLE) {
mainLayout.setVisibility(View.GONE);
} else {
mainLayout.setVisibility(View.VISIBLE);
}
}
}

private int convertSizeToDp(int dp) {
return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
}

}
