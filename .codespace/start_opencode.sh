#!/bin/sh
if tmux has-session -t opencode 2>/dev/null; then
exit 0
fi
tmux new-session -d -s opencode "cd /workspaces/opencode && opencode pair --remote >> /tmp/opencode.log 2>&1"
