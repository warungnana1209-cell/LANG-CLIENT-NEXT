#include <jni.h>
#include <android/log.h>

#define LOG_TAG "LangClientJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_langclient_app_bridge_NativeGameBridge_nativeInit(JNIEnv*, jobject) {
    LOGI("nativeInit stub called (engine integration pending Stage 10)");
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_langclient_app_bridge_NativeGameBridge_nativeStart(
    JNIEnv* env, jobject, jstring host, jint port, jstring nickname) {
    const char* h = host ? env->GetStringUTFChars(host, nullptr) : "unknown";
    const char* n = nickname ? env->GetStringUTFChars(nickname, nullptr) : "Player";
    LOGI("nativeStart stub: %s:%d as %s", h, port, n);
    if (host) env->ReleaseStringUTFChars(host, h);
    if (nickname) env->ReleaseStringUTFChars(nickname, n);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_langclient_app_bridge_NativeGameBridge_nativeStop(JNIEnv*, jobject) {
    LOGI("nativeStop stub called");
}

JNIEXPORT void JNICALL
Java_com_langclient_app_bridge_NativeGameBridge_nativePause(JNIEnv*, jobject) {
    LOGI("nativePause stub called");
}

JNIEXPORT void JNICALL
Java_com_langclient_app_bridge_NativeGameBridge_nativeResume(JNIEnv*, jobject) {
    LOGI("nativeResume stub called");
}

}
