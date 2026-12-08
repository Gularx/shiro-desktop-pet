const fs = require('fs');
const os = require('os');
const http = require('http');
const https = require('https');
const path = require('path');
const { spawn } = require('child_process');
const { app, BrowserWindow, Tray, Menu, screen, ipcMain, nativeImage } = require('electron');

const STATUS_PORT = 17899;

// ==================== ISOLATED CHILD PROCESS: CUTE HAND-DRAWN CITY SEARCH CARD ====================
// Running the search card in its own OS process guarantees Windows NEVER sends WM_NCACTIVATE
// back to the frameless transparent pet window (so the pale-blue classic titlebar NEVER appears!).
if (process.env.SHIRO_CITY_DIALOG === '1') {
  app.whenReady().then(() => {
    const dlg = new BrowserWindow({
      width: 320,
      height: 142,
      title: '搜索天气城市',
      frame: false,
      transparent: true,
      resizable: false,
      minimizable: false,
      maximizable: false,
      alwaysOnTop: true,
      skipTaskbar: true,
      autoHideMenuBar: true,
      hasShadow: false,
      backgroundColor: '#00000000',
      webPreferences: {
        nodeIntegration: false,
        contextIsolation: true,
      },
    });
    dlg.setMenu(null);
    const html = `<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><style>
      *{box-sizing:border-box;}
      html,body{margin:0;padding:8px;width:100%;height:100%;background:transparent;font-family:"PingFang SC","Microsoft YaHei",sans-serif;color:#231f20;user-select:none;overflow:hidden;}
      .card{width:100%;height:100%;background:#fffdf4;border:2.5px solid #231f20;border-radius:16px;padding:10px 13px;box-shadow:4px 4px 0 rgba(35,31,32,0.18);display:flex;flex-direction:column;gap:8px;}
      .top{display:flex;align-items:center;justify-content:space-between;-webkit-app-region:drag;}
      .tip{font-size:12.5px;font-weight:800;}
      .x{-webkit-app-region:no-drag;border:none;background:transparent;font-size:15px;font-weight:800;color:#8b7e74;cursor:pointer;padding:0 3px;line-height:1;}
      .x:hover{color:#231f20;}
      .row{display:flex;gap:6px;}
      input{flex:1;min-width:0;border:2px solid #231f20;border-radius:10px;padding:6px 10px;font-size:13px;font-weight:600;background:#fff;color:#231f20;outline:none;}
      input:focus{background:#fffbeb;}
      button.ok{border:2px solid #231f20;background:#ffda6b;border-radius:10px;padding:6px 13px;font-size:12.5px;font-weight:800;color:#231f20;cursor:pointer;}
      button.ok:hover{background:#ffd043;}
      #msg{font-size:11.5px;font-weight:600;color:#7c6f64;min-height:15px;}
    </style></head><body>
      <div class="card">
        <div class="top"><span class="tip">📍 搜索天气城市</span><button class="x" id="cls" title="关闭">✕</button></div>
        <div class="row"><input id="inp" placeholder="输入城市名（如 宁波 / 三亚 / 东京）" autofocus /><button class="ok" id="ok">确定</button></div>
        <div id="msg">按回车或点确定即可切换~</div>
      </div>
      <script>
        const inp = document.getElementById('inp');
        const msg = document.getElementById('msg');
        async function go() {
          const v = inp.value.trim();
          if (!v) return;
          msg.style.color = '#3d5a80';
          msg.textContent = '正在查找并切换天气…';
          try {
            const resp = await fetch('http://127.0.0.1:${STATUS_PORT}/city', {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ city: v }),
            });
            const r = await resp.json();
            if (r && r.ok) window.close();
            else { msg.style.color = '#c44545'; msg.textContent = (r && r.error) || '没找到这个城市，换个名字试试~'; }
          } catch (_) {
            msg.style.color = '#c44545';
            msg.textContent = '连接桌宠失败，请重试~';
          }
        }
        document.getElementById('ok').onclick = go;
        document.getElementById('cls').onclick = () => window.close();
        inp.onkeydown = (e) => { if (e.key === 'Enter') go(); if (e.key === 'Escape') window.close(); };
        setTimeout(() => inp.focus(), 30);
      </script></body></html>`;
    dlg.loadURL('data:text/html;charset=utf-8,' + encodeURIComponent(html));
    dlg.on('closed', () => app.exit(0));
  });
  return;
}

let statusServer = null;
let weatherTimer = null;

function httpGetJson(url) {
  return new Promise((resolve, reject) => {
    const lib = url.startsWith('https') ? https : http;
    const req = lib.get(url, { timeout: 6000, headers: { 'User-Agent': 'shin-shiro-pet/1.0' } }, (res) => {
      let data = '';
      res.on('data', (c) => { data += c; });
      res.on('end', () => {
        try { resolve(JSON.parse(data)); } catch (e) { reject(e); }
      });
    });
    req.on('error', reject);
    req.on('timeout', () => { req.destroy(); reject(new Error('timeout')); });
  });
}

function mapWmoWeather(code, isDay) {
  if (code === 0) return { kind: 'clear', icon: isDay ? '☀️' : '🌙', desc: isDay ? '晴朗' : '晴夜' };
  if (code <= 3) return { kind: 'cloudy', icon: isDay ? '🌤️' : '☁️', desc: code === 3 ? '阴天' : '多云' };
  if (code === 45 || code === 48) return { kind: 'fog', icon: '🌫️', desc: '有雾' };
  if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return { kind: 'rain', icon: '🌧️', desc: '下雨' };
  if ((code >= 71 && code <= 77) || (code >= 85 && code <= 86)) return { kind: 'snow', icon: '❄️', desc: '下雪' };
  if (code >= 95) return { kind: 'storm', icon: '⛈️', desc: '雷雨' };
  return { kind: 'cloudy', icon: '🌤️', desc: '多云' };
}

const BUILTIN_CITIES = {
  '北京': { name: '北京', lat: 39.9042, lon: 116.4074 },
  '上海': { name: '上海', lat: 31.2304, lon: 121.4737 },
  '广州': { name: '广州', lat: 23.1291, lon: 113.2644 },
  '深圳': { name: '深圳', lat: 22.5431, lon: 114.0579 },
  '杭州': { name: '杭州', lat: 30.2741, lon: 120.1551 },
  '成都': { name: '成都', lat: 30.5728, lon: 104.0668 },
  '武汉': { name: '武汉', lat: 30.5928, lon: 114.3055 },
  '南京': { name: '南京', lat: 32.0603, lon: 118.7969 },
  '重庆': { name: '重庆', lat: 29.5630, lon: 106.5516 },
  '西安': { name: '西安', lat: 34.3416, lon: 108.9398 },
  '长沙': { name: '长沙', lat: 28.2282, lon: 112.9388 },
  '苏州': { name: '苏州', lat: 31.2989, lon: 120.5853 },
  '天津': { name: '天津', lat: 39.3434, lon: 117.3616 },
  '厦门': { name: '厦门', lat: 24.4798, lon: 118.0894 },
  '青岛': { name: '青岛', lat: 36.0671, lon: 120.3826 },
  '哈尔滨': { name: '哈尔滨', lat: 45.8038, lon: 126.5349 },
};

async function resolveCityCoords(rawName) {
  const name = String(rawName || '').trim().replace(/市$/, '');
  if (!name) return null;
  if (BUILTIN_CITIES[name]) return BUILTIN_CITIES[name];
  try {
    const geo = await httpGetJson(
      `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(name)}&count=1&language=zh&format=json`
    );
    if (geo && Array.isArray(geo.results) && geo.results.length > 0) {
      const r = geo.results[0];
      return { name: r.name || name, lat: r.latitude, lon: r.longitude };
    }
  } catch (_) {}
  return null;
}

async function fetchLiveWeather(announce = false, forceAnnounce = false) {
  if (!win || win.isDestroyed()) return;
  try {
    let loc = null;
    const cfg = loadConfig();
    const isCustom = !!(cfg.weatherCity && typeof cfg.weatherCity.lat === 'number' && typeof cfg.weatherCity.lon === 'number');
    if (isCustom) {
      loc = { city: cfg.weatherCity.name || '', lat: cfg.weatherCity.lat, lon: cfg.weatherCity.lon };
    }
    if (!loc) {
      try {
        const r1 = await httpGetJson('http://ip-api.com/json/?lang=zh-CN');
        if (r1 && typeof r1.lat === 'number') loc = { city: r1.city || '', lat: r1.lat, lon: r1.lon };
      } catch (_) {}
    }
    if (!loc) {
      const r2 = await httpGetJson('https://ipwho.is/');
      if (r2 && typeof r2.latitude === 'number') loc = { city: r2.city || '', lat: r2.latitude, lon: r2.longitude };
    }
    if (!loc) return;

    const w = await httpGetJson(
      `https://api.open-meteo.com/v1/forecast?latitude=${loc.lat}&longitude=${loc.lon}&current_weather=true`
    );
    if (!w || !w.current_weather) return;
    const cw = w.current_weather;
    const mapped = mapWmoWeather(cw.weathercode, cw.is_day);
    const tempRounded = Math.round(cw.temperature);
    const windSpeed = typeof cw.windspeed === 'number' ? cw.windspeed : 0;
    // Upgrade clear/cloudy to extreme weather kinds when windy / scorching hot / freezing cold
    if (mapped.kind === 'clear' || mapped.kind === 'cloudy') {
      if (windSpeed >= 30) {
        mapped.kind = 'wind';
        mapped.icon = '💨';
        mapped.desc = '大风';
      } else if (tempRounded >= 33) {
        mapped.kind = 'hot';
        mapped.icon = '🥵';
        mapped.desc = '高温';
      } else if (tempRounded <= 0) {
        mapped.kind = 'cold';
        mapped.icon = '🥶';
        mapped.desc = '严寒';
      }
    }
    const payload = {
      city: loc.city,
      temp: tempRounded,
      kind: mapped.kind,
      icon: mapped.icon,
      desc: mapped.desc,
      isCustom,
      announce,
      forceAnnounce,
      ts: Date.now(),
    };
    if (win && !win.isDestroyed()) {
      win.webContents.send('pet:weather', payload);
    }
  } catch (_) {}
}

// Auto-register portable Antigravity global hooks on startup (zero Node.js needed on friend's PC!)
function syncAgyHooks() {
  try {
    const configDir = path.join(os.homedir(), '.gemini', 'config');
    const hooksFile = path.join(configDir, 'hooks.json');
    fs.mkdirSync(configDir, { recursive: true });

    let existing = {};
    if (fs.existsSync(hooksFile)) {
      try {
        existing = JSON.parse(fs.readFileSync(hooksFile, 'utf8'));
      } catch (_) {
        existing = {};
      }
    }

    const hookRunner = app.isPackaged
      ? path.join(process.resourcesPath, 'run_hook.cmd')
      : path.join(__dirname, 'run_hook.cmd');
    const cmd = `"${hookRunner}"`;

    existing['desktop-pet-status-bridge'] = {
      enabled: true,
      SessionStart: [{ type: 'command', command: cmd, timeout: 5 }],
      PreInvocation: [{ type: 'command', command: cmd, timeout: 5 }],
      PostToolUse: [{ matcher: '*', hooks: [{ type: 'command', command: cmd, timeout: 5 }] }],
      Stop: [{ type: 'command', command: cmd, timeout: 5 }],
    };

    fs.writeFileSync(hooksFile, JSON.stringify(existing, null, 2), 'utf8');
  } catch (_) {}
}

let win = null;
let tray = null;
let rebuildTrayMenu = null;
let alwaysOnTop = true;
let cursorTimer = null;
let dragTimer = null;
let dragOffset = null;

function getAutoStartOptions() {
  if (app.isPackaged) {
    return { path: process.execPath, args: [] };
  }
  return { path: process.execPath, args: [path.resolve(__dirname)] };
}

function getAutoStartEnabled() {
  try {
    const opts = getAutoStartOptions();
    return !!app.getLoginItemSettings(opts).openAtLogin;
  } catch (_) {
    return false;
  }
}

function setAutoStartEnabled(enabled) {
  try {
    const opts = getAutoStartOptions();
    app.setLoginItemSettings({
      openAtLogin: !!enabled,
      path: opts.path,
      args: opts.args,
    });
  } catch (_) {}
  const actual = getAutoStartEnabled();
  if (typeof rebuildTrayMenu === 'function') rebuildTrayMenu();
  if (win && !win.isDestroyed()) {
    win.webContents.send('pet:autostart-changed', actual);
  }
  return actual;
}

const WIN_W = 500;
const WIN_H = 390;

const gotLock = app.requestSingleInstanceLock();
if (!gotLock) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (win && !win.isVisible()) win.showInactive();
  });
}

function getConfigPath() {
  return path.join(app.getPath('userData'), 'pet-config.json');
}

function loadConfig() {
  try {
    const p = getConfigPath();
    if (fs.existsSync(p)) return JSON.parse(fs.readFileSync(p, 'utf8')) || {};
  } catch (_) {}
  return {};
}

function saveConfig(patch) {
  try {
    const p = getConfigPath();
    fs.mkdirSync(path.dirname(p), { recursive: true });
    const next = { ...loadConfig(), ...patch };
    fs.writeFileSync(p, JSON.stringify(next, null, 2), 'utf8');
  } catch (_) {}
}

function isPositionVisibleOnAnyDisplay(x, y) {
  const displays = screen.getAllDisplays();
  for (const d of displays) {
    const wa = d.workArea;
    const overlapW = Math.min(x + WIN_W, wa.x + wa.width) - Math.max(x, wa.x);
    const overlapH = Math.min(y + WIN_H, wa.y + wa.height) - Math.max(y, wa.y);
    if (overlapW >= 80 && overlapH >= 80) return true;
  }
  return false;
}

function placeBottomRight(persist = false) {
  if (!win) return;
  const { workArea } = screen.getPrimaryDisplay();
  const x = Math.round(workArea.x + workArea.width - WIN_W - 12);
  const y = Math.round(workArea.y + workArea.height - WIN_H + 18);
  win.setPosition(x, y);
  if (persist) saveConfig({ pos: { x, y } });
}

function placeInitialPosition() {
  if (!win) return;
  const cfg = loadConfig();
  if (cfg.pos && typeof cfg.pos.x === 'number' && typeof cfg.pos.y === 'number') {
    const x = Math.round(cfg.pos.x);
    const y = Math.round(cfg.pos.y);
    if (isPositionVisibleOnAnyDisplay(x, y)) {
      win.setPosition(x, y);
      return;
    }
  }
  placeBottomRight(false);
}

function createWindow() {
  win = new BrowserWindow({
    width: WIN_W,
    height: WIN_H,
    title: '',
    transparent: true,
    frame: false,
    thickFrame: false,
    focusable: false,
    autoHideMenuBar: true,
    alwaysOnTop: true,
    skipTaskbar: true,
    resizable: false,
    minimizable: false,
    maximizable: false,
    fullscreenable: false,
    hasShadow: false,
    backgroundColor: '#00000000',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
    },
  });

  // Prevent Chromium from ever calling Win32 SetWindowText("index.html") on the frameless pet window
  win.on('page-title-updated', (e) => e.preventDefault());
  win.setMenu(null);
  win.setAlwaysOnTop(true, 'screen-saver');
  win.setIgnoreMouseEvents(true, { forward: true });
  placeInitialPosition();
  win.loadFile(path.join(__dirname, 'index.html'));

  // Poll global Windows cursor at ~30fps so eyes follow cursor anywhere on desktop
  cursorTimer = setInterval(() => {
    if (!win || win.isDestroyed() || !win.isVisible()) return;
    const pt = screen.getCursorScreenPoint();
    const b = win.getBounds();
    win.webContents.send('pet:global-cursor', {
      x: pt.x - b.x,
      y: pt.y - b.y,
    });
  }, 33);

  // Localhost HTTP bridge (127.0.0.1:17899) for instant 0ms Antigravity hook push & isolated city search
  statusServer = http.createServer((req, res) => {
    res.setHeader('Access-Control-Allow-Origin', '*');
    res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
    if (req.method === 'OPTIONS') {
      res.writeHead(204);
      res.end();
      return;
    }
    if (req.method === 'POST' && req.url === '/status') {
      let body = '';
      req.on('data', (c) => { body += c; });
      req.on('end', () => {
        try {
          const data = JSON.parse(body);
          if (win && !win.isDestroyed()) {
            win.webContents.send('pet:agy-status', data);
          }
        } catch (_) {}
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end('{"ok":true}');
      });
    } else if (req.method === 'POST' && req.url === '/city') {
      let body = '';
      req.on('data', (c) => { body += c; });
      req.on('end', async () => {
        try {
          const data = JSON.parse(body || '{}');
          const trimmed = String(data.city || '').trim();
          const resolved = await resolveCityCoords(trimmed);
          if (!resolved) {
            res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
            res.end(JSON.stringify({ ok: false, error: '没找到这个城市，换个常见城市名试试~' }));
            return;
          }
          saveConfig({ weatherCity: resolved });
          fetchLiveWeather(true, true);
          res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
          res.end(JSON.stringify({ ok: true, city: resolved.name }));
        } catch (_) {
          res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
          res.end(JSON.stringify({ ok: false, error: '切换失败，请重试~' }));
        }
      });
    } else {
      res.writeHead(404);
      res.end();
    }
  });
  statusServer.on('error', () => {});
  statusServer.listen(STATUS_PORT, '127.0.0.1');

  // Fetch live local weather after startup & refresh every 30 min
  setTimeout(() => fetchLiveWeather(true), 2200);
  weatherTimer = setInterval(() => fetchLiveWeather(false), 30 * 60 * 1000);

  win.on('closed', () => {
    if (cursorTimer) clearInterval(cursorTimer);
    if (dragTimer) clearInterval(dragTimer);
    if (weatherTimer) clearInterval(weatherTimer);
    if (statusServer) { try { statusServer.close(); } catch (_) {} }
    win = null;
  });
}

function createTray() {
  const iconPath = path.join(__dirname, 'assets_tv', 'shiro_normal.png');
  const icon = nativeImage.createFromPath(iconPath).resize({ width: 32, height: 32 });
  tray = new Tray(icon);
  tray.setToolTip('小新 & 小白 摸摸头桌宠');

  const rebuildMenu = () => {
    const visible = win && win.isVisible();
    const autoStart = getAutoStartEnabled();
    const menu = Menu.buildFromTemplate([
      { label: '小新 & 小白 摸摸头桌宠', enabled: false },
      { type: 'separator' },
      {
        label: '📺 切换为原版番剧画风',
        click: () => win && win.webContents.send('pet:switch-theme', 'tv'),
      },
      {
        label: '🎨 切换为软萌蜡笔绘本风',
        click: () => win && win.webContents.send('pet:switch-theme', 'crayon'),
      },
      { type: 'separator' },
      {
        label: alwaysOnTop ? '✓ 始终置顶' : '  始终置顶',
        click: () => {
          alwaysOnTop = !alwaysOnTop;
          if (win) win.setAlwaysOnTop(alwaysOnTop, alwaysOnTop ? 'screen-saver' : 'normal');
          rebuildMenu();
        },
      },
      {
        label: autoStart ? '✓ 开机自动启动' : '  开机自动启动',
        click: () => {
          setAutoStartEnabled(!getAutoStartEnabled());
        },
      },
      {
        label: '📍 重置位置到右下角',
        click: () => {
          if (win) {
            win.showInactive();
            placeBottomRight(true);
          }
        },
      },
      {
        label: visible ? '👁️ 隐藏桌宠' : '👁️ 显示桌宠',
        click: () => {
          if (!win) return;
          if (win.isVisible()) win.hide();
          else win.showInactive();
          rebuildMenu();
        },
      },
      { type: 'separator' },
      {
        label: '🚪 退出桌宠',
        click: () => app.exit(0),
      },
    ]);
    tray.setContextMenu(menu);
  };

  rebuildTrayMenu = rebuildMenu;
  rebuildMenu();
  tray.on('double-click', () => {
    if (!win) return;
    if (win.isVisible()) win.hide();
    else win.showInactive();
    rebuildMenu();
  });
}

// IPC handlers
ipcMain.on('pet:set-ignore-mouse', (_e, ignore) => {
  if (!win || win.isDestroyed()) return;
  if (ignore) {
    win.setIgnoreMouseEvents(true, { forward: true });
  } else {
    win.setIgnoreMouseEvents(false);
  }
});

ipcMain.on('pet:start-drag', () => {
  if (!win || win.isDestroyed()) return;
  const pt = screen.getCursorScreenPoint();
  const b = win.getBounds();
  dragOffset = { x: pt.x - b.x, y: pt.y - b.y };
  if (dragTimer) clearInterval(dragTimer);
  dragTimer = setInterval(() => {
    if (!win || win.isDestroyed() || !dragOffset) return;
    const cur = screen.getCursorScreenPoint();
    win.setPosition(Math.round(cur.x - dragOffset.x), Math.round(cur.y - dragOffset.y));
  }, 16);
});

ipcMain.on('pet:end-drag', () => {
  if (dragTimer) {
    clearInterval(dragTimer);
    dragTimer = null;
  }
  dragOffset = null;
  if (win && !win.isDestroyed()) {
    const b = win.getBounds();
    if (isPositionVisibleOnAnyDisplay(b.x, b.y)) {
      saveConfig({ pos: { x: b.x, y: b.y } });
    }
  }
});

ipcMain.on('pet:refresh-weather', () => {
  fetchLiveWeather(true);
});

ipcMain.handle('pet:get-weather-city', () => {
  const cfg = loadConfig();
  return cfg.weatherCity ? cfg.weatherCity.name : null;
});

ipcMain.handle('pet:set-weather-city', async (_e, cityName) => {
  const trimmed = String(cityName || '').trim();
  if (!trimmed || trimmed === 'auto') {
    saveConfig({ weatherCity: null });
    fetchLiveWeather(true, true);
    return { ok: true, city: null };
  }
  const resolved = await resolveCityCoords(trimmed);
  if (!resolved) {
    return { ok: false, error: '没找到这个城市，换个常见城市名试试~' };
  }
  saveConfig({ weatherCity: resolved });
  fetchLiveWeather(true, true);
  return { ok: true, city: resolved.name };
});

let cityDialogProc = null;

function openCustomCityDialog() {
  if (cityDialogProc && !cityDialogProc.killed) return;
  const args = app.isPackaged ? [] : [path.resolve(__dirname)];
  cityDialogProc = spawn(process.execPath, args, {
    env: { ...process.env, SHIRO_CITY_DIALOG: '1' },
    stdio: 'ignore',
    windowsHide: false,
  });
  cityDialogProc.on('exit', () => {
    cityDialogProc = null;
  });
}

ipcMain.on('pet:open-city-search', () => {
  openCustomCityDialog();
});

ipcMain.handle('pet:get-autostart', () => getAutoStartEnabled());

ipcMain.handle('pet:set-autostart', (_e, enabled) => setAutoStartEnabled(!!enabled));

ipcMain.handle('pet:get-local-tips', () => {
  try {
    const p = path.join(__dirname, 'local_tips.json');
    if (fs.existsSync(p)) {
      const parsed = JSON.parse(fs.readFileSync(p, 'utf8'));
      if (Array.isArray(parsed)) return parsed;
    }
  } catch (_) {}
  return [];
});

ipcMain.on('pet:quit', () => {
  app.exit(0);
});

app.whenReady().then(() => {
  const cfg = loadConfig();
  if (!cfg.autoStartInitialized) {
    setAutoStartEnabled(true);
    saveConfig({ autoStartInitialized: true });
  }
  syncAgyHooks();
  createWindow();
  createTray();
});

app.on('window-all-closed', () => {
  app.quit();
});
