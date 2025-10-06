#include <jni.h>
#include <string>
#include <android/log.h>

#define LOG_TAG "OpenCV_Native"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_example_opencv_MainActivity_stringFromJNI(
        JNIEnv* env,
        jobject /* this */) {
    std::string hello = "Hello from JNI! OpenCV Native Working!";
    LOGI("JNI stringFromJNI called successfully");
    return env->NewStringUTF(hello.c_str());
}

JNIEXPORT void JNICALL
Java_com_example_opencv_MainActivity_processFrame(
        JNIEnv* env,
        jobject /* this */,
        jlong addrRgba) {
    LOGI("JNI processFrame called with address: %ld", addrRgba);
    // Native processing will be added here later
}

JNIEXPORT jint JNICALL
Java_com_example_opencv_MainActivity_detectEdges(
        JNIEnv* env,
        jobject /* this */,
        jlong addrRgba,
        jlong addrGray) {
    LOGI("JNI detectEdges called");
    // Return mock edge count for now
    return 150;
}

}