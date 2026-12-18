#!/usr/bin/env bash
# Runs every model setup through llama-server on the phone, one after another.
# usage: tools/server-bench/run_all.sh <adb-serial> <out-dir>
# Skips a setup whose results file already exists, so a dropped adb connection costs only one run.
set -u
export MSYS_NO_PATHCONV=1 PYTHONIOENCODING=utf-8
D=$1; OUT=$2; mkdir -p "$OUT"
HERE=$(cd "$(dirname "$0")" && pwd -W 2>/dev/null || pwd); ROOT=$HERE/../..
DS=$ROOT/androidCMP/src/androidTest/kotlin/io/github/raghavsatyadev/grammarfix/engine/GecEvalDataset.kt
PR=$ROOT/composeApp/src/commonMain/kotlin/io/github/raghavsatyadev/grammarfix/engine/Prompts.kt
adb -s "$D" forward tcp:8080 tcp:8080 >/dev/null

# name | model file | prompt format | extra llama-server args
SETUPS="qwen3-a|qwen3-1.7b.gguf|qwen|
lfm3|LFM3-1.7B-Q4_K_M.gguf|lfm3|
q35-2b|Qwen3.5-2B-Q4_K_M.gguf|qwen|
q35-2b-mtp2|Qwen3.5-2B-Q4_K_M.gguf|qwen|--spec-type draft-mtp --spec-draft-n-max 2
q35-08b|Qwen3.5-0.8B-Q4_K_M.gguf|qwen|
q35-08b-mtp2|Qwen3.5-0.8B-Q4_K_M.gguf|qwen|--spec-type draft-mtp --spec-draft-n-max 2
qwen3-b|qwen3-1.7b.gguf|qwen|"

echo "$SETUPS" | while IFS='|' read -r name model fmt extra; do
  [ -s "$OUT/$name.tsv" ] && { echo "skip $name"; continue; }
  adb -s "$D" shell "cd /data/local/tmp/gf && BIN=${BIN:-llama-server-b11982} timeout 100 sh serve.sh $model $extra" </dev/null >/dev/null
  # adb shell can return before the server is up; wait until this model answers /props.
  ok=""
  for _ in $(seq 1 60); do
    curl -s -m 3 localhost:8080/props | grep -q "$model" && { ok=1; break; }
    sleep 2
  done
  [ -z "$ok" ] && { echo "FAIL $name: server did not come up"; continue; }
  if ! python -I "$HERE/drive.py" "$DS" "$PR" "$OUT/$name" 1 "$fmt" >"$OUT/$name.log" 2>&1; then
    echo "FAIL $name: $(tail -1 "$OUT/$name.log")"; rm -f "$OUT/$name.tsv"; continue
  fi
  rss=$(adb -s "$D" shell 'grep VmRSS /proc/$(pidof llama-server-b11982 llama-server | cut -d" " -f1)/status' </dev/null | tr -s ' \t' ' ')
  score=$(python -I "$ROOT/tools/gec-eval/score.py" "$OUT/$name.tsv" | grep -E "changed anyway|F0.5" | tr -s ' ' | tr '\n' ';')
  echo "$name | $(tail -1 "$OUT/$name.log") | $rss | $score" | tee -a "$OUT/summary.txt"
done
adb -s "$D" shell 'for p in $(pidof llama-server llama-server-b11982); do kill $p; done' </dev/null
