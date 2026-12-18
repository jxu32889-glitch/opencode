#!/bin/bash
set -u
echo '== proc =='
ps -eo pid,ppid,tty,lstart,cmd | grep '[t]erminal_mcp.py' || echo NO_PROC
if pgrep -f '^[^ ]*python3 [^ ]*[.]codespace/terminal_mcp[.]py$' >/dev/null 2>&1; then echo PROCESS_FOUND=yes; else echo PROCESS_FOUND=no; fi
echo '== log =='
tail -n 30 /tmp/codespace-terminal-mcp.log 2>/dev/null || echo NO_LOG
echo '== curl =='
curl -s -o /dev/null -w 'LOCAL_HTTP=%{http_code}\n' http://127.0.0.1:8787/mcp || true
echo '== poststart =='
grep -A3 'Running the postStartCommand' /workspaces/.codespaces/.persistedshare/creation.log 2>/dev/null | tail -n 8 || true
if grep -A3 'Running the postStartCommand' /workspaces/.codespaces/.persistedshare/creation.log 2>/dev/null | tail -n 8 | grep -q 'start_terminal_mcp.sh'; then echo POSTSTART_NEW=yes; else echo POSTSTART_NEW=no; fi
echo '== configs =='
python3 - <<'PY'
import json
paths=["/workspaces/opencode/.devcontainer/devcontainer.json","/workspaces/.codespaces/.persistedshare/repo_devcontainer.json","/workspaces/.codespaces/shared/merged_devcontainer.json"]
for p in paths:
    try:
        d=json.load(open(p))
        c=d.get('postStartCommand','')
        print(p, 'SCRIPT_BASED='+str('start_terminal_mcp.sh' in c).lower())
    except Exception as e:
        print(p,'ERR',type(e).__name__)
PY
echo VERIFY_DONE
