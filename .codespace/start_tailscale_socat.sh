#!/bin/sh
set -u

CERT=/home/codespace/.openclaw/certs/openclaw.crt
KEY=/home/codespace/.openclaw/certs/openclaw.key
LOG=/tmp/socat.log

# 1. tailscaled 固定 state
if ! pgrep -x tailscaled >/dev/null 2>&1; then
  sudo mkdir -p /var/lib/tailscale
  sudo tailscaled --state=/var/lib/tailscale/tailscaled.state --statedir=/var/lib/tailscale >/tmp/tailscaled.log 2>&1 &
  sleep 3
fi

# 2. 若未登录，尝试 authkey（优先环境变量）
if ! tailscale status >/dev/null 2>&1; then
  if [ -n "${TAILSCALE_AUTHKEY:-}" ]; then
    sudo tailscale up --authkey="${TAILSCALE_AUTHKEY}" >/tmp/tailscale-up.log 2>&1
  else
    echo "Tailscale not logged in; run: sudo tailscale up" >> "$LOG"
  fi
fi

# 3. 关掉 tailscale serve，避免占 443
sudo tailscale serve --https=443 off >/dev/null 2>&1 || true

# 4. 启动 socat
if [ -f "$CERT" ] && [ -f "$KEY" ]; then
  if ! pgrep -f "socat OPENSSL-LISTEN:443" >/dev/null 2>&1; then
    sudo pkill socat >/dev/null 2>&1 || true
    sudo socat OPENSSL-LISTEN:443,bind=0.0.0.0,reuseaddr,fork,cert="$CERT",key="$KEY",verify=0 TCP:127.0.0.1:18789 >"$LOG" 2>&1 &
  fi
else
  echo "Missing cert/key" >> "$LOG"
fi
