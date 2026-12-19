// State and helpers shared by the JNI source files. Everything lives in grammarfix_llama.cpp; this
// header only lets score_choices.cpp use it. Every JNI entry point holds g_mtx while it touches
// the model or context.
#pragma once

#include <jni.h>
#include <android/log.h>

#include <llama.h>

#include <cstdint>
#include <mutex>
#include <string>
#include <vector>

#define TAG "GrammarFixLlama"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, TAG, __VA_ARGS__)

namespace gfllama {

extern llama_model *       g_model;
extern llama_context *     g_ctx;
extern const llama_vocab * g_vocab;
extern std::mutex          g_mtx;

std::string jstr(JNIEnv * env, jstring s);
jstring to_jstring(JNIEnv * env, const std::string & s);
void throw_java(JNIEnv * env, const std::string & msg);
std::vector<llama_token> tokenize(const std::string & text);
bool aborted(int64_t request);

// Brings seq 0 to the end of `tokens`, reusing the cached KV state of `prefix` when it is
// non-empty. The last token's logits are then ready. False on failure or abort.
bool prefill(const std::string & prefix, const std::vector<llama_token> & tokens, int64_t request);

} // namespace gfllama
