// nativeScoreChoices: reads the log-probability of fixed answers instead of generating one. It
// shares the prefix cache with nativeCompleteWithPrefix (see the header of grammarfix_llama.cpp).
#include "grammarfix_internal.h"

#include <algorithm>
#include <cmath>

using namespace gfllama;

namespace {

// log(sum(exp(logits))) over the whole vocabulary, computed stably.
float log_sum_exp(const float * logits, int32_t n_vocab) {
    float max = logits[0];
    for (int32_t i = 1; i < n_vocab; ++i) max = std::max(max, logits[i]);
    double sum = 0.0;
    for (int32_t i = 0; i < n_vocab; ++i) sum += std::exp((double) (logits[i] - max));
    return max + (float) std::log(sum);
}

} // namespace

extern "C" {

// Scores fixed candidate answers instead of generating one ("System One"). `prompt` is decoded once
// -- reusing the cached KV state of `prefix` when it is non-empty, exactly as
// nativeCompleteWithPrefix does -- and then, for each candidate, its tokens are appended, their
// log-probabilities read from the logits, and the cache is rolled back to the end of the prompt
// (llama_memory_seq_rm) before the next one. A single-token candidate costs no decode at all: its
// probability is already in the prompt's last logits.
//
// Candidates are tokenised on their own, so each should start with the space that would follow the
// prompt (" formal", " No"). Returns two floats per candidate: the summed natural-log probability
// of its tokens and how many tokens that was, so the caller can normalise by length. An aborted
// call returns an empty array.
JNIEXPORT jfloatArray JNICALL
Java_io_github_raghavsatyadev_grammarfix_llama_LlamaNative_nativeScoreChoices(
        JNIEnv * env, jobject, jstring jprefix, jstring jprompt, jobjectArray jchoices, jlong request) {
    std::lock_guard<std::mutex> lock(g_mtx);
    if (!g_model || !g_ctx) {
        throw_java(env, "Model is not loaded");
        return nullptr;
    }

    const std::string prefix = jstr(env, jprefix);
    const std::string prompt = jstr(env, jprompt);
    if (prompt.compare(0, prefix.size(), prefix) != 0) {
        throw_java(env, "Prompt does not start with its prefix");
        return nullptr;
    }
    const jsize n_choices = jchoices ? env->GetArrayLength(jchoices) : 0;
    std::vector<std::vector<llama_token>> choices((size_t) n_choices);
    size_t longest = 0;
    for (jsize i = 0; i < n_choices; ++i) {
        auto js = (jstring) env->GetObjectArrayElement(jchoices, i);
        choices[(size_t) i] = tokenize(jstr(env, js));
        env->DeleteLocalRef(js);
        longest = std::max(longest, choices[(size_t) i].size());
    }

    const std::vector<llama_token> tokens = tokenize(prompt);
    const int32_t n_ctx = (int32_t) llama_n_ctx(g_ctx);
    if (tokens.empty()) {
        throw_java(env, "Prompt produced no tokens");
        return nullptr;
    }
    if ((int32_t) (tokens.size() + longest) >= n_ctx) {
        throw_java(env, "Prompt is too long for the context window");
        return nullptr;
    }

    const int64_t req = (int64_t) request;
    if (!prefill(prefix, tokens, req)) {
        if (aborted(req)) return env->NewFloatArray(0);
        throw_java(env, "Failed to decode prompt");
        return nullptr;
    }

    // Decoding the first multi-token candidate overwrites the prompt's last logits, so keep the
    // log-probability they give every possible first token.
    const int32_t n_vocab = llama_vocab_n_tokens(g_vocab);
    std::vector<float> first((size_t) n_vocab);
    {
        const float * logits = llama_get_logits_ith(g_ctx, -1);
        const float   lse    = log_sum_exp(logits, n_vocab);
        for (int32_t v = 0; v < n_vocab; ++v) first[(size_t) v] = logits[v] - lse;
    }

    const llama_pos    n_prompt = (llama_pos) tokens.size();
    llama_memory_t     mem      = llama_get_memory(g_ctx);
    llama_batch_ext *  batch    = llama_batch_ext_init(g_ctx);
    if (!batch) {
        throw_java(env, "Failed to allocate batch");
        return nullptr;
    }
    std::vector<float> out((size_t) n_choices * 2, 0.0f);
    for (jsize c = 0; c < n_choices; ++c) {
        if (aborted(req)) {
            llama_batch_ext_free(batch);
            return env->NewFloatArray(0);
        }
        const std::vector<llama_token> & toks = choices[(size_t) c];
        if (toks.empty()) {
            out[(size_t) c * 2] = -INFINITY;
            continue;
        }
        double sum = first[(size_t) toks[0]];
        if (toks.size() > 1) {
            // Every token but the last is decoded, each with logits: each predicts the next one.
            const int32_t n = (int32_t) toks.size() - 1;
            llama_batch_ext_clear(batch);
            bool batch_ok = true;
            for (int32_t k = 0; k < n; ++k) {
                const int32_t idx = llama_batch_ext_add_token(batch, 0, toks[(size_t) k]);
                if (idx < 0) { batch_ok = false; break; }
                const llama_pos p = n_prompt + k;
                llama_batch_ext_set_pos(batch, idx, &p);
                llama_batch_ext_set_output_logits(batch, idx, true);
            }
            const int rc = batch_ok ? llama_process(g_ctx, LLAMA_PROCESS_TYPE_DECODE, batch) : -1;
            if (rc != 0) {
                llama_batch_ext_free(batch);
                throw_java(env, "Failed to decode a choice");
                return nullptr;
            }
            for (int32_t k = 0; k < n; ++k) {
                const float * logits = llama_get_logits_ith(g_ctx, k);
                sum += logits[toks[(size_t) k + 1]] - log_sum_exp(logits, n_vocab);
            }
            // Back to the end of the prompt, so the next candidate follows the prompt alone.
            if (!llama_memory_seq_rm(mem, 0, n_prompt, -1)) {
                llama_batch_ext_free(batch);
                throw_java(env, "Failed to roll the KV cache back");
                return nullptr;
            }
        }
        out[(size_t) c * 2]     = (float) sum;
        out[(size_t) c * 2 + 1] = (float) toks.size();
    }
    llama_batch_ext_free(batch);

    jfloatArray result = env->NewFloatArray((jsize) out.size());
    env->SetFloatArrayRegion(result, 0, (jsize) out.size(), out.data());
    return result;
}

} // extern "C"
