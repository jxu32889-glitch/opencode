#!/usr/bin/env python3
import json
import os
import shutil
import subprocess
import sys
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

HOST = "0.0.0.0"
PORT = int(os.environ.get("TERMINAL_MCP_PORT", "8787"))
TOKEN = os.environ.get("TERMINAL_MCP_TOKEN", "")
MAX_OUTPUT = 20000

if not TOKEN:
    print("TERMINAL_MCP_TOKEN is required", file=sys.stderr, flush=True)
    sys.exit(1)


def clip(value, limit=MAX_OUTPUT):
    if value is None:
        return ""
    if isinstance(value, bytes):
        value = value.decode("utf-8", errors="replace")
    value = str(value)
    return value if len(value) <= limit else value[:limit] + "\n...[truncated]"


def exec_command(args):
    command = args.get("command")
    if not command:
        raise ValueError("command is required")
    cwd = args.get("cwd") or None
    timeout = args.get("timeout", 30)
    try:
        timeout = min(max(float(timeout), 1), 300)
    except Exception:
        timeout = 30
    try:
        proc = subprocess.run(
            command,
            shell=True,
            cwd=cwd,
            text=True,
            capture_output=True,
            timeout=timeout,
        )
        return {
            "exit_code": proc.returncode,
            "stdout": clip(proc.stdout),
            "stderr": clip(proc.stderr),
        }
    except subprocess.TimeoutExpired as exc:
        return {
            "exit_code": -1,
            "stdout": clip(exc.stdout),
            "stderr": "timeout after %s seconds" % timeout,
        }


def list_dir(args):
    path = os.path.abspath(args.get("path") or ".")
    entries = []
    for name in sorted(os.listdir(path)):
        full = os.path.join(path, name)
        try:
            size = os.path.getsize(full)
        except OSError:
            size = 0
        entries.append({
            "name": name,
            "path": full,
            "type": "dir" if os.path.isdir(full) else "file",
            "size": size,
        })
    return {"path": path, "entries": entries[:500]}


def read_file(args):
    path = os.path.abspath(args.get("path") or "")
    if not path:
        raise ValueError("path is required")
    max_bytes = int(args.get("max_bytes", MAX_OUTPUT))
    with open(path, "rb") as handle:
        data = handle.read(max_bytes + 1)
    truncated = len(data) > max_bytes
    return {
        "path": path,
        "content": data[:max_bytes].decode("utf-8", errors="replace"),
        "truncated": truncated,
    }


def write_file(args):
    path = os.path.abspath(args.get("path") or "")
    if not path:
        raise ValueError("path is required")
    content = args.get("content", "")
    parent = os.path.dirname(path)
    if parent:
        os.makedirs(parent, exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        handle.write(content)
    return {"path": path, "bytes": os.path.getsize(path)}


def delete_path(args):
    path = os.path.abspath(args.get("path") or "")
    if not path:
        raise ValueError("path is required")
    home = os.path.expanduser("~")
    if path in ("/", home) or path.count("/") < 2:
        raise ValueError("refuse to delete dangerous path: " + path)
    if not os.path.exists(path):
        return {"path": path, "existed": False}
    if os.path.isdir(path) and not os.path.islink(path):
        shutil.rmtree(path)
    else:
        os.remove(path)
    return {"path": path, "deleted": True}


def publish_port():
    codespace = os.environ.get("CODESPACE_NAME")
    gh = shutil.which("gh")
    if not codespace or not gh:
        print("Port publish skipped: missing CODESPACE_NAME or gh", flush=True)
        return
    try:
        result = subprocess.run(
            [gh, "codespace", "ports", "visibility", "8787:public", "-c", codespace],
            capture_output=True,
            text=True,
            timeout=20,
        )
        if result.returncode != 0:
            detail = (result.stderr or result.stdout or "").strip()
            print("Port publish failed (ignored): " + detail, flush=True)
    except Exception as exc:
        print("Port publish error (ignored): %s" % exc, flush=True)


TOOLS = [
    {
        "name": "exec_command",
        "description": "在 Codespace 中执行 shell 命令，可指定 cwd 和超时秒数",
        "inputSchema": {
            "type": "object",
            "properties": {
                "command": {"type": "string"},
                "cwd": {"type": "string"},
                "timeout": {"type": "number", "default": 30},
            },
            "required": ["command"],
        },
    },
    {
        "name": "list_dir",
        "description": "列出目录内容",
        "inputSchema": {
            "type": "object",
            "properties": {"path": {"type": "string"}},
        },
    },
    {
        "name": "read_file",
        "description": "读取文本文件",
        "inputSchema": {
            "type": "object",
            "properties": {"path": {"type": "string"}, "max_bytes": {"type": "number", "default": 20000}},
            "required": ["path"],
        },
    },
    {
        "name": "write_file",
        "description": "写入文本文件",
        "inputSchema": {
            "type": "object",
            "properties": {"path": {"type": "string"}, "content": {"type": "string"}},
            "required": ["path", "content"],
        },
    },
    {
        "name": "delete_path",
        "description": "删除文件或目录，删除前需要确认路径",
        "inputSchema": {
            "type": "object",
            "properties": {"path": {"type": "string"}},
            "required": ["path"],
        },
    },
]


class Handler(BaseHTTPRequestHandler):
    server_version = "CodespaceTerminalMCP/1.0"

    def log_message(self, fmt, *args):
        print(fmt % args, flush=True)

    def send_json(self, code, obj=None):
        body = b"" if obj is None else json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Headers", "authorization, content-type, mcp-session-id")
        self.end_headers()
        if body:
            self.wfile.write(body)

    def authorized(self):
        return self.headers.get("Authorization", "") == "Bearer " + TOKEN

    def do_OPTIONS(self):
        self.send_json(204)

    def do_GET(self):
        self.send_json(405, {"error": "Method Not Allowed"})

    def do_POST(self):
        if self.path.split("?")[0] != "/mcp":
            self.send_json(404, {"error": "Not found"})
            return
        if not self.authorized():
            self.send_json(401, {"error": "Unauthorized"})
            return
        try:
            length = int(self.headers.get("Content-Length", "0") or "0")
            body = json.loads(self.rfile.read(length).decode("utf-8"))
        except Exception:
            self.send_json(400, {
                "jsonrpc": "2.0",
                "id": None,
                "error": {"code": -32700, "message": "Parse error"},
            })
            return
        messages = body if isinstance(body, list) else [body]
        responses = []
        for msg in messages:
            if not isinstance(msg, dict):
                continue
            mid = msg.get("id")
            method = msg.get("method")
            if method == "initialize":
                params = msg.get("params") or {}
                responses.append({
                    "jsonrpc": "2.0",
                    "id": mid,
                    "result": {
                        "protocolVersion": params.get("protocolVersion") or "2024-11-05",
                        "capabilities": {"tools": {}},
                        "serverInfo": {"name": "codespace-terminal-mcp", "version": "1.0.0"},
                    },
                })
            elif method == "notifications/initialized":
                pass
            elif method == "ping":
                responses.append({"jsonrpc": "2.0", "id": mid, "result": {}})
            elif method == "tools/list":
                responses.append({"jsonrpc": "2.0", "id": mid, "result": {"tools": TOOLS}})
            elif method == "tools/call":
                params = msg.get("params") or {}
                name = params.get("name")
                args = params.get("arguments") or {}
                try:
                    if name == "exec_command":
                        result = exec_command(args)
                    elif name == "list_dir":
                        result = list_dir(args)
                    elif name == "read_file":
                        result = read_file(args)
                    elif name == "write_file":
                        result = write_file(args)
                    elif name == "delete_path":
                        result = delete_path(args)
                    else:
                        raise ValueError("Unknown tool: %s" % name)
                    responses.append({
                        "jsonrpc": "2.0",
                        "id": mid,
                        "result": {
                            "content": [{
                                "type": "text",
                                "text": json.dumps(result, ensure_ascii=False, indent=2),
                            }],
                            "isError": False,
                        },
                    })
                except Exception as exc:
                    responses.append({
                        "jsonrpc": "2.0",
                        "id": mid,
                        "result": {
                            "content": [{"type": "text", "text": str(exc)}],
                            "isError": True,
                        },
                    })
            elif mid is not None:
                responses.append({
                    "jsonrpc": "2.0",
                    "id": mid,
                    "error": {"code": -32601, "message": "Method not found"},
                })
        if not responses:
            self.send_json(202)
        else:
            self.send_json(200, responses[0] if len(responses) == 1 else responses)


if __name__ == "__main__":
    server = ThreadingHTTPServer((HOST, PORT), Handler)
    print("Codespace Terminal MCP listening on %s:%s" % (HOST, PORT), flush=True)
    threading.Thread(target=publish_port, daemon=True).start()
    server.serve_forever()
