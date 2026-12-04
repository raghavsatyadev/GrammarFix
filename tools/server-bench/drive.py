"""Runs the gec-eval set through a llama-server on the phone (adb forward tcp:8080).
Usage: python drive.py <dataset.kt> <prompts.kt> <out-prefix> [reps] [qwen|lfm3]
qwen: Qwen3/Qwen3.5 non-thinking turns (what the app sends). lfm3: LFM3's template, where every
assistant turn opens with an empty <think></think> (no newlines); the server adds BOS itself.
Writes <out>.tsv (score.py format) and <out>.json (per-call server timings)."""
import json, re, sys, time, urllib.request

ds_src = open(sys.argv[1], encoding="utf-8").read()
pr_src = open(sys.argv[2], encoding="utf-8").read()
out = sys.argv[3]
reps = int(sys.argv[4]) if len(sys.argv) > 4 else 1
fmt = sys.argv[5] if len(sys.argv) > 5 else "qwen"
past_think, answer_think = ("<think></think>", "<think></think>") if fmt == "lfm3" else ("", "<think>\n\n</think>\n\n")


def kstr(s):
    return "".join(json.loads('"' + p + '"') for p in re.findall(r'"((?:[^"\\]|\\.)*)"', s))


samples = []
for m in re.finditer(r'clean\((\d+),\s*("(?:[^"\\]|\\.)*")\)', ds_src):
    t = kstr(m.group(2)); samples.append((int(m.group(1)), "clean", t, t))
for m in re.finditer(r'GecSample\(\s*(\d+),\s*"([\w-]+)",\s*((?:"(?:[^"\\]|\\.)*"\s*\+?\s*)+),\s*((?:"(?:[^"\\]|\\.)*"\s*\+?\s*)+),?\s*\)', ds_src):
    samples.append((int(m.group(1)), m.group(2), kstr(m.group(3)), kstr(m.group(4))))
samples.sort()

proof = pr_src[pr_src.index("object Proofread"):]
system = kstr(proof[proof.index("SYSTEM ="):proof.index("val EXAMPLES")])
ex_block = proof[proof.index("listOf("):proof.index("\n      )\n")]
ex_block = re.sub(r"//[^\n]*", "", ex_block)
pairs = re.findall(r'("(?:[^"\\]|\\.)*")\s*to\s*("(?:[^"\\]|\\.)*")', ex_block)
opening = f"<|im_start|>system\n{system}<|im_end|>\n"
for a, b in pairs:
    opening += f"<|im_start|>user\n{kstr(a)}<|im_end|>\n<|im_start|>assistant\n{kstr(b)}<|im_end|>\n"
opening += "<|im_start|>user\n"


def clean_out(s):
    s = s.strip()
    if "</think>" in s:
        s = s.rsplit("</think>", 1)[1].strip()
    for stop in ("<|im_end|>", "<|endoftext|>", "<|im_start|>"):
        s = s.split(stop)[0].strip()
    return s


def call(text):
    prompt = opening + text + "<|im_end|>\n<|im_start|>assistant\n" + answer_think
    body = json.dumps({"prompt": prompt, "n_predict": 256, "temperature": 0, "top_k": 1,
                       "cache_prompt": False, "stop": ["<|im_end|>"]}).encode()
    req = urllib.request.Request("http://127.0.0.1:8080/completion", body,
                                 {"Content-Type": "application/json"})
    t0 = time.time()
    r = json.load(urllib.request.urlopen(req, timeout=300))
    return r, int((time.time() - t0) * 1000)


print(f"{len(samples)} samples, {sum(s[1] == 'clean' for s in samples)} clean, examples={len(pairs)}")
call(samples[0][2])  # warm-up
rows, timings = ["id\tcategory\tinput\texpected\tactual\tlatency_ms"], []
for rep in range(reps):
    for sid, cat, inp, exp in samples:
        r, ms = call(inp)
        actual = clean_out(r["content"]).replace("\t", " ").replace("\n", " ")
        t = r.get("timings", {}); t["wall_ms"] = ms; t["id"] = sid; timings.append(t)
        if rep == 0:
            rows.append(f"{sid}\t{cat}\t{inp}\t{exp}\t{actual}\t{ms}")
open(out + ".tsv", "w", encoding="utf-8").write("\n".join(rows) + "\n")
json.dump(timings, open(out + ".json", "w"), indent=0)
n = len(timings)
agg = lambda k: sum(t.get(k, 0) for t in timings)
print(f"calls={n} wall={agg('wall_ms')/n:.0f}ms prompt={agg('prompt_ms')/n:.0f}ms "
      f"pred={agg('predicted_ms')/n:.0f}ms decode_tps={agg('predicted_n')/agg('predicted_ms')*1000:.1f} "
      f"draft={agg('draft_n')} accepted={agg('draft_n_accepted')}")
