// Prompt-lookup speculative decoding for the proofreading completion.
//
// A proofread mostly copies the user's text, so the tokens that come next are usually already in
// the prompt. After each accepted token we look for the last few generated tokens earlier in the
// prompt (or the output so far), take the tokens that followed them as a draft, and check the whole
// draft with one llama_decode. Each drafted token is kept only while it equals the greedy choice at
// that position, so this is still greedy decoding; it just commits several tokens per decode when
// the draft is right. No second model and no extra memory beyond a few rejected KV cells.
//
// Same idea as llama.cpp's examples/lookup and its ngram-simple speculative type (common/ is not
// built for Android here, so this is a small standalone version of it).
//
// Caveat: a batched check computes logits with a different batch shape than one-token decoding,
// which can change float accumulation order and, rarely, the greedy argmax (see the header of
// grammarfix_llama.cpp). So output with lookup on can differ from output with it off. That is why
// it is behind LlamaNative.lookupDraftTokens and off by default.
#pragma once

#include <llama.h>

#include <cstdint>
#include <functional>
#include <vector>

struct LookupStats {
    int32_t decodes  = 0;   // llama_decode calls during generation
    int32_t drafted  = 0;   // draft tokens sent for checking
    int32_t accepted = 0;   // draft tokens that matched the greedy choice
};

// Greedy generation after `history` (the prompt) has been decoded and its last logits are ready.
// Drafts up to `n_draft` tokens per step. Returns the generated tokens, end-of-generation excluded.
// Stops early when `aborted()` turns true or a decode fails.
std::vector<llama_token> lookup_generate(llama_context * ctx, const llama_vocab * vocab,
                                         std::vector<llama_token> history, int32_t max_tokens,
                                         int32_t n_draft, const std::function<bool()> & aborted,
                                         LookupStats & stats);
