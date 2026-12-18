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

TOKEN_FILE=/workspaces/opencode/.codespace/.token
if [ ! -s "$TOKEN_FILE" ]; then
  if [ -n "${TERMINAL_MCP_TOKEN:-}" ]; then
    umask 077
    printf '%s' "$TERMINAL_MCP_TOKEN" > "$TOKEN_FILE"
  elif [ -f /workspaces/.codespaces/shared/user-secrets-envs.json ]; then
    python3 - <<'PY' >> "$LOG" 2>&1
import json, os, re
p='/workspaces/opencode/.codespace/.token'
try:
    d=json.load(open('/workspaces/.codespaces/shared/user-secrets-envs.json'))
    v=d.get('TERMINAL_MCP_TOKEN')
    if isinstance(v,str):
        v=v.strip()
        if re.fullmatch(r'[A-Za-z0-9_-]{32}', v):
            os.makedirs(os.path.dirname(p),exist_ok=True)
            with open(p,'w') as f: f.write(v)
            os.chmod(p,0o600)
            print('TOKEN_FILE_RESTORED')
        else:
            print('TOKEN_FILE_RESTORE_INVALID_LEN', len(v))
    else:
        print('TOKEN_FILE_RESTORE_MISSING')
except Exception as e:
    print('TOKEN_FILE_RESTORE_ERROR', type(e).__name__)
PY
  fi
fi

if [ -s "$TOKEN_FILE" ]; then
  TERMINAL_MCP_TOKEN=$(cat "$TOKEN_FILE")
  export TERMINAL_MCP_TOKEN
fi

if ! pgrep -f '^[^ ]*python3 [^ ]*[.]codespace/terminal_mcp[.]py$' >/dev/null 2>&1; then
  nohup python3 /workspaces/opencode/.codespace/terminal_mcp.py >> "$LOG" 2>&1 &
fi

sleep 1
if [ -n "${CODESPACE_NAME:-}" ] && command -v gh >/dev/null 2>&1; then
  gh codespace ports visibility 8787:public -c "$CODESPACE_NAME" >> "$LOG" 2>&1 || true
fi
exit 0
