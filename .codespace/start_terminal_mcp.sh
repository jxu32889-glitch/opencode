#!/bin/sh
LOG=/tmp/codespace-terminal-mcp.log
echo "$(date '+%F %T') start_terminal_mcp.sh invoked" >> "$LOG"
cd /workspaces/opencode || exit 0

LOCK=/tmp/codespace-terminal-mcp.lock
exec 9>"$LOCK"
flock -n 9 || exit 0

if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  git fetch origin main
  git pull --ff-only origin main >> "$LOG" 2>&1 || true
fi

if [ -z "${TERMINAL_MCP_TOKEN:-}" ] && [ -f /workspaces/opencode/.codespace/.token ]; then
  TERMINAL_MCP_TOKEN=$(cat /workspaces/opencode/.codespace/.token)
  export TERMINAL_MCP_TOKEN
fi

if ! pgrep -f '^[^ ]*python3 [^ ]*[.]codespace/terminal_mcp[.]py$' >/dev/null 2>&1; then
  nohup python3 /workspaces/opencode/.codespace/terminal_mcp.py >> "$LOG" 2>&1 &
fi

sleep 1
gh codespace ports visibility 8787:public -c "$CODESPACE_NAME" >> "$LOG" 2>&1 || true
exit 0
