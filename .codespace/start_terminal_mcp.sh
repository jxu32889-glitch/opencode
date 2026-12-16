#!/bin/sh
echo "$(date '+%F %T') start_terminal_mcp.sh invoked" >> /tmp/codespace-terminal-mcp.log
cd /workspaces/opencode || exit 0
git fetch origin main
git pull --ff-only origin main >> /tmp/codespace-terminal-mcp.log 2>&1 || true
pgrep -f '^[^ ]*python3 [^ ]*[.]codespace/terminal_mcp[.]py$' >/dev/null || nohup python3 /workspaces/opencode/.codespace/terminal_mcp.py >> /tmp/codespace-terminal-mcp.log 2>&1 &
sleep 1
gh codespace ports visibility 8787:public -c "$CODESPACE_NAME" >> /tmp/codespace-terminal-mcp.log 2>&1 || true
exit 0
