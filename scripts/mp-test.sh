#!/usr/bin/env bash
# Multiplayer test: starts a dedicated server (runMpServer) on a fresh world, then a client
# (runMpClient) that joins it and plays through the mod's features. Prints the results and exits
# non-zero if a check failed or the server logged an error from this mod or Psi.
#
#   scripts/mp-test.sh
set -u
cd "$(dirname "$0")/.."

SERVER_DIR=runs/mp-server
CLIENT_DIR=runs/mp-client
PORT=25570
SERVER_LOG="$SERVER_DIR/mp-server.out"
CLIENT_LOG="$CLIENT_DIR/mp-client.out"
RESULTS="$CLIENT_DIR/rpsideas_mp_results.txt"

# Fresh world with a non-default server config, so the test can see it reach the client
rm -rf "$SERVER_DIR/world" "$RESULTS"
mkdir -p "$SERVER_DIR/defaultconfigs" "$CLIENT_DIR"
echo "eula=true" > "$SERVER_DIR/eula.txt"
cat > "$SERVER_DIR/server.properties" <<EOF
server-port=$PORT
online-mode=false
enforce-secure-profile=false
spawn-protection=0
level-type=minecraft\:flat
generate-structures=false
spawn-monsters=false
difficulty=peaceful
view-distance=6
simulation-distance=6
EOF
cat > "$SERVER_DIR/defaultconfigs/rpsideas-server.toml" <<EOF
[gauss_rifle]
	shot_cost = 111
EOF

echo "Starting server..."
./gradlew runMpServer > "$SERVER_LOG" 2>&1 &
SERVER_PID=$!
trap 'kill $SERVER_PID 2>/dev/null' EXIT

for _ in $(seq 1 300); do
    if grep -q 'Done (' "$SERVER_LOG" 2>/dev/null; then
        break
    fi
    if ! kill -0 $SERVER_PID 2>/dev/null; then
        echo "Server exited during startup, see $SERVER_LOG"
        exit 1
    fi
    sleep 1
done
if ! grep -q 'Done (' "$SERVER_LOG"; then
    echo "Server did not start within 5 minutes, see $SERVER_LOG"
    exit 1
fi

echo "Server up, starting client..."
./gradlew runMpClient > "$CLIENT_LOG" 2>&1

# The client tells the server to stop when it is done; give it a moment
for _ in $(seq 1 60); do
    kill -0 $SERVER_PID 2>/dev/null || break
    sleep 1
done

status=0
if [ -f "$RESULTS" ]; then
    cat "$RESULTS"
    grep -q '^FAIL' "$RESULTS" && status=1
else
    echo "No results, see $CLIENT_LOG"
    status=1
fi

errors=$(grep -E '/(ERROR|FATAL)\]' "$SERVER_LOG" "$CLIENT_LOG" | grep -iE 'rpsideas|psi' | grep -v '\[mp test\] FAIL')
if [ -n "$errors" ]; then
    echo
    echo "Errors from rpsideas or Psi in the logs:"
    echo "$errors" | head -40
    status=1
fi
exit $status
