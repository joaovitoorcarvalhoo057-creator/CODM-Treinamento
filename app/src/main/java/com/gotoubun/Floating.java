package com.gotoubun;

import android.annotation.SuppressLint;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Random;

public class Floating extends Service {

    static {
        System.loadLibrary("nino");
    }

    private WindowManager windowManager;
    private Point screenSize = new Point();
    private int screenWidth, screenHeight, screenDpi;
    private float density;
    private int type;

    // Layouts
    private RelativeLayout iconLayout;
    private LinearLayout mainLayout;
    private CanvasView canvasLayout;
    private ImageView iconImg;
    private TextView textTitle;

    // Layout Params
    private WindowManager.LayoutParams iconLayoutParams;
    private WindowManager.LayoutParams mainLayoutParams;
    private WindowManager.LayoutParams canvasLayoutParams;

    // Config
    private SharedPreferences configPrefs;
    private final String[] listTab = new String[]{"Player Visual", "Aim Menu", "Settings"};
    private final LinearLayout[] pageLayouts = new LinearLayout[listTab.length];
    private int lastSelectedPage = 0;
    private String M_RAND_TITLE = "-";

    // UI Constants
    private final int layoutWidth = 400; // Em DP
    private final int layoutHeight = 225;
    private final int iconSize = 40;
    private final int menuButtonSize = 30;

    // Threads & Handler
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Thread mUpdateCanvas;
    private Thread mUpdateThread;
    private volatile boolean isRunning = false;
    private final long sleepTime = 16; // ~60 FPS

    // Native Methods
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
        screenDpi = getResources().getDisplayMetrics().densityDpi;
        density = getResources().getDisplayMetrics().density;

        type = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ?
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY;
    }

    private void initConfig() {
        configPrefs = getSharedPreferences("config", MODE_PRIVATE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Garante que o serviço se mantenha vivo como Foreground
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForeground(1001, createNotification());
        }
        return START_STICKY; // Mude para STICKY para evitar que o sistema mate o serviço
    }

    private android.app.Notification createNotification() {
        String channelId = "floating_service";
        android.app.NotificationChannel channel = new android.app.NotificationChannel(
                channelId, "Floating Service", android.app.NotificationManager.IMPORTANCE_LOW);
        android.app.NotificationManager notificationManager = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (notificationManager != null) notificationManager.createNotificationChannel(channel);

        return new android.app.Notification.Builder(this, channelId)
                .setContentTitle("Cheat Engine Ativo")
                .setContentText("Monitorando memória...")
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
        
        // Interrompe threads
        if (mUpdateCanvas != null) mUpdateCanvas.interrupt();
        if (mUpdateThread != null) mUpdateThread.interrupt();
        
        // Remove views com segurança
        removeViewSafely(iconLayout);
        removeViewSafely(mainLayout);
        removeViewSafely(canvasLayout);
        
        // Limpa handler
        mainHandler.removeCallbacksAndMessages(null);
        
        super.onDestroy();
    }

    private void removeViewSafely(View view) {
        if (view != null && windowManager != null) {
            try {
                windowManager.removeView(view);
            } catch (IllegalArgumentException e) {
                // View não estava adicionada, ignore
            }
        }
    }

    // ----------------------------
    // THREADS (CORRIGIDAS)
    // ----------------------------
    private void startUpdateThreads() {
        isRunning = true;

        mUpdateCanvas = new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
            while (isRunning && !Thread.currentThread().isInterrupted()) {
                try {
                    if (canvasLayout != null) {
                        canvasLayout.postInvalidate();
                    }
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    break;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }, "CanvasUpdater");
        mUpdateCanvas.start();

        mUpdateThread = new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
            while (isRunning && !Thread.currentThread().isInterrupted()) {
                try {
                    long t1 = System.currentTimeMillis();
                    
                    // Verificação de tela (pouco frequente)
                    if (t1 % 1000 < sleepTime) { // Aproximadamente 1x por segundo
                        Display display = windowManager.getDefaultDisplay();
                        Point size = new Point();
                        display.getRealSize(size);
                        if (screenWidth != size.x || screenHeight != size.y) {
                            screenWidth = size.x;
                            screenHeight = size.y;
                            mainHandler.sendEmptyMessage(0); // Atualiza layout na main thread
                        }
                    }

                    // Atualização de título (visual)
                    mainHandler.sendEmptyMessage(1);

                    // Sleep dinâmico correto
                    long td = System.currentTimeMillis() - t1;
                    long delay = sleepTime - td;
                    if (delay > 0) {
                        Thread.sleep(delay);
                    }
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
            if (msg.what == 1) {
                updateTitleVisual();
            }
        }
    };

    private void updateTitleVisual() {
        try {
            String title = Title();
            if (title != null && !title.isEmpty() && M_RAND_TITLE != null && !M_RAND_TITLE.isEmpty() && textTitle != null) {
                Random random = new Random();
                char[] newTitle = title.toCharArray();
                int randIdx = random.nextInt(newTitle.length);
                int randChoose = random.nextInt(M_RAND_TITLE.length());
                newTitle[randIdx] = M_RAND_TITLE.charAt(randChoose);
                textTitle.setText(String.valueOf(newTitle));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    // ----------------------------
    // UI CRIATION
    // ----------------------------
    private void createCanvas() {
        canvasLayoutParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT, 0, getNavigationBarHeight(),
                type,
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

    private int getNavigationBarHeight() {
        boolean hasMenuKey = android.view.ViewConfiguration.get(this).hasPermanentMenuKey();
        int resourceId = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        if (resourceId > 0 && !hasMenuKey) {
            return getResources().getDimensionPixelSize(resourceId);
        }
        return 0;
    }

    private class CanvasView extends View {
        public CanvasView(Context context) {
            super(context);
        }
        
        @Override
        protected void onDraw(Canvas canvas) {
            try {
                onCanvasDraw(canvas, screenWidth, screenHeight, density);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    private void createIcon() {
        iconLayout = new RelativeLayout(this);
        RelativeLayout.LayoutParams iconParams = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        iconLayout.setLayoutParams(iconParams);

        iconImg = new ImageView(this);
        ViewGroup.LayoutParams iconImgParams = new ViewGroup.LayoutParams(convertSizeToDp(iconSize), convertSizeToDp(iconSize));
        iconImg.setLayoutParams(iconImgParams);

        try {
            String iconBase64 = "iVBORw0KGgoAAAANSUhEUgAAALUAAAC1CAYAAAAZU76pAAAgAElEQVR4nOy9CZhk51UleP63xx6REblnZda+SlXaF0uyJG+yJcsGYwPGGLptMHsPNAOYxbQ/umEYxmBoA83wNdgGhsYLnpZlYxvJsvZdKpWqSrVX5b7HHvH297/57n2RWSWbxjQjtapK9fsLVyqXWN677777n3vOubi0Lq2LbYlX+vPEcfwKPyEA1wc0A4Hu4ZM/9/MDc08+/QvXf/C9f/ZDP/LjU0gXAU1DKACNfl9IeIgQyxiWNABNrr0xQAggVpLnXHtor+zbvbT+dUuIVy4UlfP9HEQUhykFUCLo0sRPfuw3l0f7Ml3r8185/afvee+9X/mrz7wBngtN9IKUDlAsYSoaEAYIIREiQiREEscCkAIIESMUr/AFeGmdF+v8z9QAfEjEsYAZCrh6jPknvp46+dHfO7TByG+eimLc352/b89Hfuj33v2hf3t/XlrQYhNQFPgKYKy/L0DGoBzOgZ18cgHzFX+3l9a/Zr2Smfr8D+qwAyDLX9ZCD32mCUgfj/z3v90y81t/9NiNIyODtuNh2rOxH97J0bvf/sd3/8zP/Xkq2+9YQgVCCaEq33lPiiWXKhCX6o/zYb2ugtqDA1Om4Hgx1FQMI+zVxDrw1T/7vautz37hWztK5ZzuBfCFjuNtG0dCLO16/3v+7MYPv/+P0qViPYaCEAp8KaEoCiyoXKJQeQL9Uq4+H9brKqjbFL8yhFAAM5Jw/BimZkIJAC/t4ZHf+u3bWw8+/LV9qmIaoQ+HNoJmAVU3xJHF2c7i3pG/vPEtb/3E9e+4ayY9vhERdPgQMKBCfUXf6aX1/2e9vsoPD4AZAG4HsVVAGwpMSEgESEkTLSXEQ7/0az86vP/5T6ecFSF1ATXS0WfmIcMIK2kDU92Oe8zzP+uPjf353jvuev6md9yJvpFRyABQLiXq82K9voL6uyyKecVu42//7Yd/9LqO+5fSriuuGsOMNQg3wmrOhWWlUWiESIcC+2uLs5O68qWBG2/6wra73/nY5ttui3OZIhSoUKjEjnqYkAKEcQAtEIBKeGGCnqwdMCppaNMpuLAB/0T28EH6b36eAIjNGIJQljhGHEcQVOfTPYJQmAhQLt0ueF0K6nNXFANqjM7CDP7bT/3sL7zJjf5A8duYbNSwZ9PlaHeXIToufBFDZk0IGSMjMphvOJh17GOrEn+HbaOf33jXm1665p3vRGVwDFFAiAsQ6xrSMoG2gx5iqMQJtL12Dhj+Ru+HUiKUESJVQFWTUFeh9A6yXD8+URRDUTQCaC6t3roU1C9bHiBNuApQnz2B+378J3/";  
            ";

            byte[] decodedString = android.util.Base64.decode(
                    iconBase64,
                    android.util.Base64.DEFAULT
            );

            android.graphics.Bitmap decodedByte =
                    android.graphics.BitmapFactory.decodeByteArray(
                            decodedString, 0, decodedString.length
                    );

            if (decodedByte != null) {
                iconImg.setImageBitmap(decodedByte);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        iconLayout.addView(iconImg);
    }
