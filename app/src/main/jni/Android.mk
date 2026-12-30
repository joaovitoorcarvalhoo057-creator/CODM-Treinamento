LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

# Nome da biblioteca (deve bater com System.loadLibrary("nino"))
LOCAL_MODULE    := nino

# Flags de compilação
LOCAL_CFLAGS += -Wno-error=format-security -fvisibility=hidden -ffunction-sections -fdata-sections
LOCAL_CPPFLAGS += -Wno-error=format-security -fvisibility=hidden -ffunction-sections -fdata-sections -std=c++17
LOCAL_LDFLAGS += -Wl,--gc-sections

# Caminhos de inclusão de headers
LOCAL_C_INCLUDES := $(LOCAL_PATH)

# Arquivos de código
LOCAL_SRC_FILES 		:= Main.cpp \
                              Tools.cpp \
                              fake_dlfcn.cpp \
							  Il2Cpp.cpp \
                              Engine/Paint.cpp \
                              Engine/Canvas.cpp \
                              Engine/Rect.cpp \
                              Engine/Typeface.cpp \
                              Engine/Path.cpp \
                              Substrate/hde64.c \
                              Substrate/SubstrateDebug.cpp \
                              Substrate/SubstrateHook.cpp \
                              Substrate/SubstratePosixMemory.cpp \
                              Substrate/And64InlineHook.cpp
	
# Recursos de C++
LOCAL_CPP_FEATURES := exceptions

# Bibliotecas de linkagem
LOCAL_LDLIBS := -llog -landroid -lz

# Compila como biblioteca compartilhada
include $(BUILD_SHARED_LIBRARY)
