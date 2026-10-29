# server-bench

Compares GGUF models for the Proofread task on a phone. It runs upstream `llama-server` on the
device and sends the gec-eval set (`GecEvalDataset.kt`, 56 samples) with the app's own system
prompt and examples (`Prompts.kt`). The app is not touched, so new llama.cpp versions and models
can be tried before the app's submodule is bumped.

## Files

- `serve.sh`: runs on the device. Starts `llama-server` on port 8080 for one model.
- `drive.py`: runs on the PC. Sends every sample (temperature 0) and writes `<out>.tsv` in
  `tools/gec-eval/score.py` format plus `<out>.json` with the server's own timings.
- `run_all.sh <adb-serial> <out-dir>`: runs each setup in turn and appends speed, RSS and score
  to `<out-dir>/summary.txt`. A setup whose `.tsv` exists is skipped, so a rerun picks up after
  a dropped adb connection.
- `med.py <out>/*.json`: medians of wall, prefill and decode time; accepted/drafted for MTP.

Compare `prompt_ms` and `predicted_ms` medians, not wall time: wall time includes swap stalls
when the phone is short of free RAM.

## Building llama-server for the phone (Windows)

```bash
git clone https://github.com/ggml-org/llama.cpp llama && git -C llama checkout b11982
cmake -S llama -B build -G Ninja -DCMAKE_BUILD_TYPE=Release \
  -DCMAKE_TOOLCHAIN_FILE=$ANDROID_NDK/build/cmake/android.toolchain.cmake \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-31 \
  -DGGML_CPU_ARM_ARCH=armv8.6-a+dotprod+i8mm -DGGML_NATIVE=OFF -DGGML_OPENMP=ON \
  -DLLAMA_CURL=OFF -DLLAMA_OPENSSL=OFF \
  -DHOST_CXX_COMPILER=<host compiler>
cmake --build build --target llama-server
```

The web UI step compiles a small host tool. With no host C++ compiler on the PC, point
`HOST_CXX_COMPILER` at a stand-in that writes an empty `ui.cpp`/`ui.h` (the UI is not needed;
the server runs with `--no-webui`).

Push to the device:

```bash
adb shell mkdir -p /data/local/tmp/gf
adb push build/bin/llama-server /data/local/tmp/gf/llama-server-b11982
adb push $ANDROID_NDK/toolchains/llvm/prebuilt/windows-x86_64/lib/clang/*/lib/linux/aarch64/libomp.so /data/local/tmp/gf/
adb push serve.sh <model>.gguf /data/local/tmp/gf/
```

Remove `/data/local/tmp/gf` afterwards; the models take several GB.

## Results

See `.agents/skills/local-llm-engine/SKILL.md` (Benchmarks).
