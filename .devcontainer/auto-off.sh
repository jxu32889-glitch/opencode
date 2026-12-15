#!/bin/bash
IDLE_MIN="${AUTO_OFF_MINUTES:-30}"; NAME="${CODESPACE_NAME}"
[ -z "$NAME" ] || [ -z "$STOP_PAT" ] && { echo "[auto-off] 跳过：NAME=$NAME PAT=${STOP_PAT:+ok}"; exit 0; }
is_active(){ [ "$(who | wc -l)" -gt 0 ] && return 0; ss -tnp 2>/dev/null | grep -q 'node\|vscode-server' && return 0; return 1; }
( idle=0; echo "[auto-off] 启动 $NAME，空闲 ${IDLE_MIN} 分钟后停止 ($(date '+%H:%M'))"
  while true; do sleep 60
    if is_active; then [ $idle -gt 0 ] && echo "[auto-off] 检测到连接，重新计时 ($(date '+%H:%M'))"; idle=0
    else idle=$((idle+1)); [ $((idle%5)) -eq 0 ] && echo "[auto-off] 已空闲 ${idle} 分钟"; [ $idle -ge $IDLE_MIN ] && break; fi
  done
  echo "[auto-off] 空闲满 ${IDLE_MIN} 分钟，停止 ($(date '+%H:%M'))"
  curl -s -X POST -H "Authorization: Bearer $STOP_PAT" -H "Accept: application/vnd.github+json" \
    "https://api.github.com/user/codespaces/$NAME/stop"; echo "[auto-off] 已停止" ) > /tmp/auto-off.log 2>&1 &
disown
