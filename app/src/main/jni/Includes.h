#pragma once

// ================================================================================================================================ //
// BIBLIOTECAS PADRÃO C++
// ================================================================================================================================
#include <iostream>
#include <string>
#include <vector>
#include <map>
#include <chrono>
#include <fstream>
#include <thread>
#include <algorithm>
#include <cmath>
#include <limits>
#include <cstdint>
#include <cstddef>
#include <cstdio>
#include <cstring>
#include <cstdarg>

// ================================================================================================================================ //
// BIBLIOTECAS SISTEMA (POSIX/NDK)
// ================================================================================================================================
#include <unistd.h>
#include <sys/stat.h>
#include <sys/mman.h>
#include <sys/uio.h>
#include <fcntl.h>
#include <pthread.h>
#include <dirent.h>
#include <libgen.h>

// ================================================================================================================================ //
// ANDROID / JNI
// ================================================================================================================================
#include <jni.h>
#include <android/log.h>

// ================================================================================================================================ //
// DEFINIÇÕES DE LOG
// ================================================================================================================================
#ifndef LOG_TAG
#define LOG_TAG "CODM"
#endif

#ifdef IS_DEBUG
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)
#else
#define LOGI(...)
#define LOGD(...)
#define LOGW(...)
#define LOGE(...)
#endif

// ================================================================================================================================ //
// HELPERS GLOBAIS
// ================================================================================================================================
// Helper para criar cores ARGB (long)
inline long ARGB(int a, int r, int g, int b) {
    return (static_cast<long>(a) << 24) | (static_cast<long>(r) << 16) | (static_cast<long>(g) << 8) | static_cast<long>(b);
}

// Constantes de cor comuns
#define RED   ARGB(255, 255, 0, 0)
#define GREEN ARGB(255, 0, 255, 0)
#define BLUE  ARGB(255, 0, 0, 255)
#define PINK  ARGB(255, 255, 105, 180)
#define BLACK ARGB(255, 0, 0, 0)
#define WHITE ARGB(255, 255, 255, 255)
