#!/bin/bash
set -u
LOG=/tmp/codespace-terminal-mcp.log
cd /workspaces/opencode 2>/dev/null || { echo NO_WORKSPACE; exit 0; }

echo "== proc before =="
ps -eo pid,ppid,lstart,cmd | grep '[t]erminal_mcp.py' || echo NO_PROC
echo "== log before =="
tail -n 20 "$LOG" 2>/dev/null || echo NO_LOG

echo "== token file check/fix =="
python3 - <<'PY'
import os, re, json, glob

TOKEN_FILE='/workspaces/opencode/.codespace/.token'
PATTERN=re.compile(rb'[A-Za-z0-9_-]{32}')

def clean_bytes(b):
    try:
        s=b.strip()
        if PATTERN.fullmatch(s):
            return s
    except Exception:
        pass
    return None

def show_file():
    if not os.path.exists(TOKEN_FILE):
        print("TOKEN_FILE_EXISTS=no")
        return None
    b=open(TOKEN_FILE,'rb').read()
    c=clean_bytes(b)
    print(f"TOKEN_FILE_EXISTS=yes RAW_LEN={len(b)} STRIPPED_LEN={len(b.strip())} CLEAN32={str(bool(c)).lower()}")
    return c

cur = show_file()

def token_from_environ(path):
    try:
        data=open(path,'rb').read()
        for kv in data.split(b'\x00'):
            if kv.startswith(b'TERMINAL_MCP_TOKEN='):
                v=clean_bytes(kv.split(b'=',1)[1])
                if v:
                    return v
    except Exception:
        pass
    return None

candidates=[]
if cur:
    candidates.append(('file',cur))
v=token_from_environ('/proc/1/environ')
if v:
    candidates.append(('pid1_environ',v))
for p in sorted(glob.glob('/proc/[0-9]*/environ')):
    try:
        cmd=open(p.replace('/environ','/cmdline'),'rb').read()
        if b'terminal_mcp.py' in cmd:
            v=token_from_environ(p)
            if v:
                candidates.append(('proc_environ',v))
                break
    except Exception:
        pass
try:
    d=json.load(open('/workspaces/.codespaces/shared/user-secrets-envs.json'))
    val=d.get('TERMINAL_MCP_TOKEN')
    if isinstance(val,str):
        vb=clean_bytes(val.encode())
        if vb:
            candidates.append(('user-secrets-envs',vb))
except Exception:
    pass

if candidates:
    src,val=candidates[0]
    os.makedirs(os.path.dirname(TOKEN_FILE),exist_ok=True)
    with open(TOKEN_FILE,'wb') as f:
        f.write(val)
    os.chmod(TOKEN_FILE,0o600)
    print(f"TOKEN_FILE_FIXED=yes source={src} LEN={len(val)}")
else:
    print("TOKEN_FILE_FIXED=no no_clean_source")

show_file()
PY

echo "== fix devcontainer hooks =="
python3 - <<'PY'
import json, os
cmd = 'sh -c \'export TERMINAL_MCP_TOKEN=$(cat /workspaces/opencode/.codespace/.token); if ! pgrep -f "^[^ ]*python3 [^ ]*[.]codespace/terminal_mcp[.]py$" >/dev/null 2>&1; then nohup python3 /workspaces/opencode/.codespace/terminal_mcp.py >> /tmp/codespace-terminal-mcp.log 2>&1 & fi\''
paths=[
 '/workspaces/opencode/.devcontainer/devcontainer.json',
 '/workspaces/.codespaces/.persistedshare/repo_devcontainer.json',
]
for p in paths:
    try:
        d=json.load(open(p))
    except Exception as e:
        print(f"CONFIG_READ_FAIL {p} {type(e).__name__}")
        continue
    changed=False
    for k in ('postStartCommand','postAttachCommand'):
        if d.get(k)!=cmd:
            d[k]=cmd
            changed=True
    if changed:
        try:
            tmp=p+'.tmp'
            with open(tmp,'w') as f:
                json.dump(d,f,indent=2,ensure_ascii=False)
                f.write('\n')
            os.replace(tmp,p)
            print(f"CONFIG_FIXED {p}")
        except Exception as e:
            print(f"CONFIG_WRITE_FAIL {p} {type(e).__name__}")
    else:
        print(f"CONFIG_OK {p}")
PY

echo "== restore missing repo scripts =="
mkdir -p /workspaces/opencode/.codespace
for f in terminal_mcp.py start_terminal_mcp.sh; do
  if [ ! -s "/workspaces/opencode/.codespace/$f" ]; then
    curl -fsSL "https://raw.githubusercontent.com/jxu32889-glitch/opencode/main/.codespace/$f" -o "/workspaces/opencode/.codespace/$f" && echo "RESTORED $f" || echo "FAILED_RESTORE $f"
  fi
done
chmod +x /workspaces/opencode/.codespace/*.sh 2>/dev/null || true

echo "== ensure token matches running process =="
PATTERN='^[^ ]*python3 [^ ]*[.]codespace/terminal_mcp[.]py$'
if pgrep -f "$PATTERN" >/dev/null 2>&1; then
  PID=$(pgrep -f "$PATTERN" | head -n1)
  FILE_HASH=$(tr -d '\r\n' < /workspaces/opencode/.codespace/.token 2>/dev/null | sha256sum | awk '{print $1}')
  PROC_HASH=$(tr '\0' '\n' < "/proc/$PID/environ" 2>/dev/null | sed -n 's/^TERMINAL_MCP_TOKEN=//p' | head -n1 | tr -d '\r\n' | sha256sum | awk '{print $1}')
  if [ "$FILE_HASH" = "$PROC_HASH" ]; then
    echo TOKEN_MATCH=yes
  else
    echo TOKEN_MATCH=no
    kill "$PID" 2>/dev/null || true
    sleep 1
  fi
fi

echo "== start mcp once =="
if [ -s /workspaces/opencode/.codespace/.token ]; then
  if ! pgrep -f "$PATTERN" >/dev/null 2>&1; then
    sh -c 'export TERMINAL_MCP_TOKEN=$(cat /workspaces/opencode/.codespace/.token); nohup python3 /workspaces/opencode/.codespace/terminal_mcp.py > /tmp/codespace-terminal-mcp.log 2>&1 &'
    sleep 2
  fi
else
  echo TOKEN_FILE_EMPTY_SKIP_START
fi

echo "== proc after =="
ps -eo pid,ppid,lstart,cmd | grep '[t]erminal_mcp.py' || echo STILL_NO_PROC
echo "== listen =="
ss -ltnp 2>/dev/null | grep ':8787' || true
echo "== local http =="
curl -s -o /dev/null -w 'LOCAL_HTTP=%{http_code}\n' http://127.0.0.1:8787/mcp || true
echo "== log after =="
tail -n 30 "$LOG" 2>/dev/null || echo NO_LOG
