const http = require('http');
const path = require('path');
const { spawn } = require('child_process');

// When packaged, argv[2] is the exact path to the pet .exe; in dev it falls back to electron.exe
const PET_EXE = process.argv[2] || path.join(__dirname, 'node_modules', 'electron', 'dist', 'electron.exe');
const PET_ARGS = process.argv[3] ? [process.argv[3]] : [];

function launchPetDetached() {
  try {
    // Strip ELECTRON_RUN_AS_NODE so the launched Electron exe starts as GUI desktop pet!
    const cleanEnv = { ...process.env };
    delete cleanEnv.ELECTRON_RUN_AS_NODE;

    const child = spawn(PET_EXE, PET_ARGS, {
      cwd: path.dirname(PET_EXE),
      env: cleanEnv,
      detached: true,
      stdio: 'ignore',
      windowsHide: true,
    });
    child.unref();
  } catch (_) {}
}

const TOOL_LABELS = {
  run_command: '正在执行终端命令...',
  edit_file: '正在修改代码...',
  write_file: '正在编写文件...',
  read_file: '正在阅读代码...',
  search_web: '正在联网搜索...',
  invoke_subagent: '正在派发小助手...',
  run_workflow: '正在运行工作流...',
};

let raw = '';
process.stdin.setEncoding('utf8');
process.stdin.on('data', (chunk) => { raw += chunk; });
process.stdin.on('end', () => {
  const finish = () => {
    process.stdout.write('{}');
    process.exit(0);
  };

  try {
    const payload = raw.trim() ? JSON.parse(raw) : {};
    const ev = payload.hookEventName || '';
    const now = Date.now();
    let status = null;

    if (ev === 'SessionStart') {
      status = { state: 'hello', label: '新对话开始啦~', ts: now };
    } else if (ev === 'PreInvocation') {
      status = { state: 'thinking', label: 'AGY 正在思考中...', ts: now };
    } else if (ev === 'PostToolUse') {
      const toolName = (payload.toolCall && payload.toolCall.name) || '';
      if (payload.error) {
        status = { state: 'tool_error', tool: toolName, label: `工具出错：${toolName || '执行失败'}`, ts: now };
      } else {
        status = {
          state: 'working',
          tool: toolName,
          label: TOOL_LABELS[toolName] || (toolName ? `正在执行 ${toolName}...` : '正在后台干活...'),
          ts: now,
        };
      }
    } else if (ev === 'Stop') {
      const reason = payload.terminationReason || '';
      if (payload.error || reason === 'ERROR') {
        status = { state: 'error', label: 'AGY 任务出错啦！快去看看~', ts: now };
      } else if (reason === 'USER_CANCELED') {
        status = { state: 'idle', label: '任务已取消', ts: now };
      } else {
        status = { state: 'done', label: 'Antigravity 干完活啦！快回来看看~', ts: now };
      }
    }

    if (!status) return finish();

    const body = Buffer.from(JSON.stringify(status), 'utf8');
    const req = http.request(
      {
        hostname: '127.0.0.1',
        port: 17899,
        path: '/status',
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Content-Length': body.length,
        },
        timeout: 300,
      },
      (res) => {
        res.resume();
        finish();
      }
    );
    req.on('error', () => {
      if (ev === 'SessionStart') {
        launchPetDetached();
      }
      finish();
    });
    req.on('timeout', () => { req.destroy(); finish(); });
    req.end(body);
  } catch (_) {
    finish();
  }
});
