#!/usr/bin/env bash
###############################################################################
# kill-all.sh
#
# Stops every Job Board backend server started by start-backend.sh, plus any
# orphaned Maven / Spring Boot processes still bound to our service ports.
#
#   1. Gracefully stops processes we started (tracked via Backend/logs/*.pid).
#   2. Force-kills leftover spring-boot:run / mvnw / java processes.
#   3. Frees TCP ports 8761, 8762, 8085, 8087.
#   4. Removes stale .pid files.
#
# Usage:
#   cd /home/yamaha/Desktop/jobBoard-4ssa13-g4
#   chmod +x Backend/kill-all.sh
#   ./Backend/kill-all.sh
###############################################################################
set -uo pipefail

# ---------------------------------------------------------------------------
# Configuration
# ---------------------------------------------------------------------------
BACKEND_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="${BACKEND_DIR}/logs"

EUREKA_PORTS=(8761 8762)
GATEWAY_PORT=8085
COMMUNICATION_PORT=8087
ALL_PORTS=("${EUREKA_PORTS[@]}" "$GATEWAY_PORT" "$COMMUNICATION_PORT")

# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------
log() {
  printf '[%s] %s\n' "$(date '+%H:%M:%S')" "$*"
}

# Return 0 if port is free, 1 if something is listening.
port_is_free() {
  local port="$1"
  if fuser "${port}/tcp" >/dev/null 2>&1; then return 1; fi
  if lsof -ti:"${port}" >/dev/null 2>&1; then return 1; fi
  return 0
}

# Kill whatever is listening on a port, then verify it is free.
free_port() {
  local port="$1"
  local pids tried=0

  pids=$(fuser "${port}/tcp" 2>/dev/null | tr -s '[:space:]' ' ' | sed 's/^ *//;s/ *$//')
  if [[ -n "$pids" ]]; then
    log "[port ${port}] in use by PID(s): ${pids} — killing…"
    fuser -k "${port}/tcp" >/dev/null 2>&1 || true
    sleep 2
  fi

  pids=$(lsof -ti:"${port}" 2>/dev/null)
  if [[ -n "$pids" ]]; then
    log "[port ${port}] still held via lsof: ${pids} — killing…"
    printf '%s\n' "$pids" | xargs -r kill -9 >/dev/null 2>&1 || true
    sleep 2
  fi

  while [[ $tried -lt 15 ]]; do
    if port_is_free "$port"; then
      log "[port ${port}] is free."
      return 0
    fi
    tried=$((tried + 1))
    sleep 1
  done

  log "[port ${port}] WARNING: still in use after waiting."
  return 1
}

# Check that a process is still alive.
proc_alive() {
  local pid="$1"
  [[ -n "$pid" ]] && kill -0 "$pid" >/dev/null 2>&1
}

# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------
main() {
  log "Job Board backend shutdown"
  log "Backend dir : ${BACKEND_DIR}"
  log "Log dir     : ${LOG_DIR}"

  mkdir -p "${LOG_DIR}"

  # 1) Gracefully stop processes we started (tracked via pid files).
  log "=== Stopping tracked servers (pid files) ==="
  local pf pid killed_any=0
  for pf in "${LOG_DIR}"/*.pid; do
    [[ -f "$pf" ]] || continue
    pid=$(cat "$pf" 2>/dev/null)
    [[ -z "$pid" ]] && continue
    if proc_alive "$pid"; then
      log "stopping PID ${pid} (from ${pf})"
      kill "$pid" >/dev/null 2>&1 || true
      killed_any=1
    fi
    rm -f "$pf"
  done

  if [[ $killed_any -eq 1 ]]; then
    sleep 3
  fi

  # 2) Force-kill any remaining orphaned maven / spring-boot / java processes.
  log "=== Force-killing leftover Maven / Spring Boot processes ==="
  local pids
  pids=$(pgrep -f 'spring-boot:run' 2>/dev/null | tr '\n' ' ' || true)
  if [[ -n "$pids" ]]; then
    log "force-killing spring-boot:run PIDs: ${pids}"
    printf '%s\n' "$pids" | xargs -r kill -9 >/dev/null 2>&1 || true
    sleep 2
  fi

  pids=$(pgrep -f './mvnw' 2>/dev/null | tr '\n' ' ' || true)
  if [[ -n "$pids" ]]; then
    log "force-killing ./mvnw PIDs: ${pids}"
    printf '%s\n' "$pids" | xargs -r kill -9 >/dev/null 2>&1 || true
    sleep 2
  fi

  # 3) Free all service ports.
  log "=== Freeing ports ${ALL_PORTS[*]} ==="
  local port
  for port in "${ALL_PORTS[@]}"; do
    free_port "$port" || log "warning: could not fully free port ${port}"
  done

  # 4) Summary.
  echo
  echo "================================================================="
  echo "BACKEND SHUTDOWN COMPLETE"
  echo "================================================================="
  echo "All tracked PIDs stopped, leftover Maven/Spring Boot processes killed,"
  echo "and ports ${ALL_PORTS[*]} released."
  echo "Logs remain under ${LOG_DIR} (remove .log files manually if desired)."
  echo "-----------------------------------------------------------------"
  exit 0
}

main "$@"
