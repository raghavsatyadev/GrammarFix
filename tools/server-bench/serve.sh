# usage (on the device): sh serve.sh <model.gguf> [llama-server args...]
# Needs llama-server and the NDK libomp.so in /data/local/tmp/gf (see README.md).
cd /data/local/tmp/gf
for p in $(pidof llama-server llama-server-b11982); do kill $p; done; sleep 2; rm -f server.log
M=$1; shift
LD_LIBRARY_PATH=/data/local/tmp/gf nohup ./${BIN:-llama-server} -m $M -t 6 -c 2048 --host 127.0.0.1 --port 8080 -np 1 --no-webui "$@" > server.log 2>&1 &
for i in $(seq 1 90); do grep -q "listening on" server.log && break; sleep 1; done
tail -3 server.log; pidof llama-server
