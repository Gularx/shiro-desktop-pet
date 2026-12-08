const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('electronPet', {
  setIgnoreMouse: (ignore) => ipcRenderer.send('pet:set-ignore-mouse', ignore),
  startDrag: () => ipcRenderer.send('pet:start-drag'),
  endDrag: () => ipcRenderer.send('pet:end-drag'),
  quit: () => ipcRenderer.send('pet:quit'),
  onGlobalCursor: (cb) => ipcRenderer.on('pet:global-cursor', (_e, pt) => cb(pt)),
  onSwitchTheme: (cb) => ipcRenderer.on('pet:switch-theme', (_e, theme) => cb(theme)),
  onAgyStatus: (cb) => ipcRenderer.on('pet:agy-status', (_e, status) => cb(status)),
  onWeather: (cb) => ipcRenderer.on('pet:weather', (_e, weather) => cb(weather)),
  refreshWeather: () => ipcRenderer.send('pet:refresh-weather'),
  getWeatherCity: () => ipcRenderer.invoke('pet:get-weather-city'),
  setWeatherCity: (cityName) => ipcRenderer.invoke('pet:set-weather-city', cityName),
  openCitySearch: () => ipcRenderer.send('pet:open-city-search'),
  getAutoStart: () => ipcRenderer.invoke('pet:get-autostart'),
  setAutoStart: (enabled) => ipcRenderer.invoke('pet:set-autostart', enabled),
  onAutoStartChanged: (cb) => ipcRenderer.on('pet:autostart-changed', (_e, enabled) => cb(enabled)),
  getLocalTips: () => ipcRenderer.invoke('pet:get-local-tips'),
});
