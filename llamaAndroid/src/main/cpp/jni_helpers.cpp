// JNI string and exception helpers shared by grammarfix_llama.cpp and score_choices.cpp.
#include "grammarfix_internal.h"

namespace gfllama {

// Converts a Java String to standard UTF-8 bytes (GetStringUTFChars returns Modified UTF-8, which
// encodes supplementary characters like emojis as surrogate pairs and aborts on invalid sequences).
std::string jstr(JNIEnv * env, jstring s) {
    if (!s) return "";
    jclass str_cls = env->FindClass("java/lang/String");
    if (!str_cls) return "";
    jmethodID get_bytes = env->GetMethodID(str_cls, "getBytes", "(Ljava/lang/String;)[B");
    jstring charset = env->NewStringUTF("UTF-8");
    std::string out;
    if (get_bytes && charset) {
        auto bytes = (jbyteArray) env->CallObjectMethod(s, get_bytes, charset);
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
        } else if (bytes) {
            const jsize len = env->GetArrayLength(bytes);
            if (len > 0) {
                out.resize((size_t) len);
                env->GetByteArrayRegion(bytes, 0, len, reinterpret_cast<jbyte *>(&out[0]));
            }
            env->DeleteLocalRef(bytes);
        }
    }
    if (charset) env->DeleteLocalRef(charset);
    env->DeleteLocalRef(str_cls);
    return out;
}

// Converts standard UTF-8 bytes (possibly containing 4-byte emojis or truncated trailing bytes)
// into a Java String without triggering ART's Modified UTF-8 CheckJNI abort.
jstring to_jstring(JNIEnv * env, const std::string & s) {
    jclass str_cls = env->FindClass("java/lang/String");
    if (!str_cls) return nullptr;
    jmethodID ctor = env->GetMethodID(str_cls, "<init>", "([BLjava/lang/String;)V");
    jstring charset = env->NewStringUTF("UTF-8");
    jbyteArray bytes = env->NewByteArray((jsize) s.size());
    jstring result = nullptr;
    if (ctor && charset && bytes) {
        if (!s.empty()) {
            env->SetByteArrayRegion(bytes, 0, (jsize) s.size(), reinterpret_cast<const jbyte *>(s.data()));
        }
        result = (jstring) env->NewObject(str_cls, ctor, bytes, charset);
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
            result = nullptr;
        }
    }
    if (bytes) env->DeleteLocalRef(bytes);
    if (charset) env->DeleteLocalRef(charset);
    env->DeleteLocalRef(str_cls);
    return result;
}

void throw_java(JNIEnv * env, const std::string & msg) {
    jclass ex = env->FindClass("java/lang/IllegalStateException");
    env->ThrowNew(ex, msg.c_str());
}

} // namespace gfllama
