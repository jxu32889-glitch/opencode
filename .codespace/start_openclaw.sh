#!/bin/bash
mkdir -p "$HOME/.openclaw"
if tmux has-session -t openclaw 2>/dev/null; then
exit 0
fi

cat > "$HOME/.openclaw/keep.sh" <<'EOF'
#!/bin/bash
echo "[$(date)] 循环守护启动" >> ~/.openclaw/gateway.log
while true; do
openclaw gateway >> ~/.openclaw/gateway.log 2>&1
echo "[$(date)] 网关退出，5秒后重启" >> ~/.openclaw/gateway.log
sleep 5
done
EOF

chmod +x "$HOME/.openclaw/keep.sh"
tmux new-session -d -s openclaw "$HOME/.openclaw/keep.sh"
