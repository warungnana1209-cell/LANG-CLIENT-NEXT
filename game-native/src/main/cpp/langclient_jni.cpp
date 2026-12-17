#include <jni.h>
#include <android/log.h>
#include <string>
#include <mutex>

#define LOG_TAG "LANGCLIENT_NATIVE"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

namespace {
std::mutex g_state_mutex;
bool g_initialized = false;
bool g_connected = false;
std::string g_host = "127.0.0.1";
int g_port = 7777;
std::string g_nickname;
int g_fps_limit = 60;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_langclient_game_bridge_NativeEngineBridge_nativeInit(
        JNIEnv* env, jobject /* thiz */, jstring packageName, jint fpsLimit) {
    std::lock_guard<std::mutex> lock(g_state_mutex);
    const char* pkg = env->GetStringUTFChars(packageName, nullptr);
    g_fps_limit = fpsLimit;
    g_initialized = true;
    LOGI("Initialized bridge for locked engine=%s fps=%d", pkg ? pkg : "", g_fps_limit);
    if (pkg) env->ReleaseStringUTFChars(packageName, pkg);
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_langclient_game_bridge_NativeEngineBridge_nativeConnect(
        JNIEnv* env, jobject /* thiz */, jstring host, jint port, jstring nickname) {
    std::lock_guard<std::mutex> lock(g_state_mutex);
    const char* h = env->GetStringUTFChars(host, nullptr);
    const char* n = env->GetStringUTFChars(nickname, nullptr);
    g_host = h ? h : "127.0.0.1";
    g_port = port;
    g_nickname = n ? n : "";
    g_connected = g_initialized && !g_nickname.empty();
    LOGI("Session prepared %s:%d nick=%s ready=%d",
         g_host.c_str(), g_port, g_nickname.c_str(), g_connected ? 1 : 0);
    if (h) env->ReleaseStringUTFChars(host, h);
    if (n) env->ReleaseStringUTFChars(nickname, n);
    return g_connected ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_langclient_game_bridge_NativeEngineBridge_nativeDisconnectAndCleanup(
        JNIEnv* /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_state_mutex);
    g_connected = false;
    g_nickname.clear();
    LOGI("Native bridge disconnected and cleaned up");
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_langclient_game_bridge_NativeEngineBridge_nativeAbiInfo(
        JNIEnv* env, jobject /* thiz */) {
#if defined(__aarch64__)
    return env->NewStringUTF("arm64-v8a");
#elif defined(__arm__)
    return env->NewStringUTF("armeabi-v7a");
#else
    return env->NewStringUTF("unknown");
#endif
}
