#!/bin/sh
LOG=/tmp/codespace-terminal-mcp.log
echo "$(date '+%F %T') start_terminal_mcp.sh invoked" >> "$LOG"
cd /workspaces/opencode || exit 0
if pgrep -f '^[^ ]*python3 [^ ]*[.]codespace/terminal_mcp[.]py$' >/dev/null; then
  exit 0
fi
nohup python3 /workspaces/opencode/.codespace/terminal_mcp.py >> "$LOG" 2>&1 &
sleep 1
if [ -n "$CODESPACE_NAME" ] && command -v gh >/dev/null 2>&1; then
  gh codespace ports visibility 8787:public -c "$CODESPACE_NAME" >> "$LOG" 2>&1 || true
fi
exit 0
