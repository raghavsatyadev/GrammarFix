#include "lookup_decode.h"

#include <algorithm>

namespace {

// Longest n-gram tried first: a 3-token match is a much better bet than a 1-token one, and a
// wrong draft costs a wider decode for nothing.
constexpr int32_t kMaxNgram = 3;
constexpr int32_t kMinNgram = 2;

// The tokens that followed the most recent earlier occurrence of the last n tokens of `history`,
// for the longest n that matches; at most `n_draft` of them. Empty when nothing matches.
std::vector<llama_token> find_draft(const std::vector<llama_token> & history, int32_t n_draft) {
    const int32_t len = (int32_t) history.size();
    if (n_draft <= 0) return {};
    for (int32_t n = kMaxNgram; n >= kMinNgram; --n) {
        if (len <= n) continue;
        const llama_token * suffix = history.data() + (len - n);
        for (int32_t j = len - n - 1; j >= 0; --j) {
            if (!std::equal(suffix, suffix + n, history.begin() + j)) continue;
            const int32_t from = j + n;
            const int32_t to   = std::min(len, from + n_draft);
            return {history.begin() + from, history.begin() + to};
        }
    }
    return {};
}

} // namespace

std::vector<llama_token> lookup_generate(llama_context * ctx, const llama_vocab * vocab,
                                         std::vector<llama_token> history, int32_t max_tokens,
                                         int32_t n_draft, const std::function<bool()> & aborted,
                                         LookupStats & stats) {
    const int32_t  n_ctx = (int32_t) llama_n_ctx(ctx);
    llama_memory_t mem   = llama_get_memory(ctx);
    llama_sampler * smpl = llama_sampler_init_greedy();
    llama_batch_ext * batch = llama_batch_ext_init(ctx);
    std::vector<llama_token> out;
    if (!batch) {
        llama_sampler_free(smpl);
        return out;
    }
    llama_pos pos = (llama_pos) history.size();   // the KV cache holds [0, pos)

    // The prompt's last logits give the first token, exactly as plain greedy decoding does.
    llama_token cur = llama_sampler_sample(smpl, ctx, -1);
    // Same bounds as generate(): at most max_tokens tokens, and pos stays below n_ctx - 1.
    while ((int32_t) out.size() < max_tokens && pos < n_ctx - 1 && !aborted()) {
        if (llama_vocab_is_eog(vocab, cur)) break;
        out.push_back(cur);
        history.push_back(cur);
        if ((int32_t) out.size() >= max_tokens) break;

        // Never draft past what the caller asked for or the context holds.
        const int32_t room = std::min(max_tokens - (int32_t) out.size(), n_ctx - 2 - (int32_t) pos);
        std::vector<llama_token> draft = find_draft(history, std::min(n_draft, room));

        llama_batch_ext_clear(batch);
        bool batch_ok = true;
        for (int32_t i = 0; i <= (int32_t) draft.size(); ++i) {
            const llama_token tok = i == 0 ? cur : draft[(size_t) i - 1];
            const int32_t idx = llama_batch_ext_add_token(batch, 0, tok);
            if (idx < 0) { batch_ok = false; break; }
            const llama_pos p = pos + i;
            llama_batch_ext_set_pos(batch, idx, &p);
            llama_batch_ext_set_output_logits(batch, idx, true);
        }
        if (!batch_ok || llama_process(ctx, LLAMA_PROCESS_TYPE_DECODE, batch) != 0) break;
        stats.decodes++;
        stats.drafted += (int32_t) draft.size();

        // Logits at batch index i predict the token after batch entry i. Keep each draft token
        // while it is what greedy decoding would have picked there.
        int32_t     kept     = 0;
        bool        finished = false;
        llama_token next     = llama_sampler_sample(smpl, ctx, 0);
        while (kept < (int32_t) draft.size() && next == draft[(size_t) kept]) {
            if (llama_vocab_is_eog(vocab, next)) { finished = true; break; }
            out.push_back(next);
            history.push_back(next);
            ++kept;
            if ((int32_t) out.size() >= max_tokens) { finished = true; break; }
            next = llama_sampler_sample(smpl, ctx, kept);
        }
        stats.accepted += kept;
        pos += 1 + kept;
        // Drop the KV cells of the rejected draft tokens; the next batch starts at `pos`.
        if (kept < (int32_t) draft.size() && !llama_memory_seq_rm(mem, 0, pos, -1)) break;
        if (finished) break;
        cur = next;
    }

    llama_batch_ext_free(batch);
    llama_sampler_free(smpl);
    return out;
}
