import json, statistics as st, sys
print("run | wall med | prefill med | decode med | decode tok/s (sum) | gen tok | accepted/drafted")
for f in sys.argv[1:]:
    t = json.load(open(f))
    m = lambda k: st.median(x.get(k, 0) for x in t)
    pn = sum(x["predicted_n"] for x in t); pm = sum(x["predicted_ms"] for x in t)
    d = sum(x.get("draft_n", 0) for x in t); a = sum(x.get("draft_n_accepted", 0) for x in t)
    print(f"{f.split('/')[-1][:-5]} | {m('wall_ms'):.0f} | {m('prompt_ms'):.0f} | {m('predicted_ms'):.0f} | "
          f"{pn / pm * 1000:.1f} | {pn} | {a}/{d}")
