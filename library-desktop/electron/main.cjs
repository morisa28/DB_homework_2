const { app, BrowserWindow, dialog } = require('electron')
const { spawn } = require('node:child_process')
const fs = require('node:fs')
const path = require('node:path')
const http = require('node:http')

let backendProcess = null

function findJavaExecutable() {
  const resourcesPath = process.resourcesPath || path.join(__dirname, '..')
  const bundledJava = process.platform === 'win32'
    ? path.join(resourcesPath, 'runtime', 'bin', 'java.exe')
    : path.join(resourcesPath, 'runtime', 'bin', 'java')
  return fs.existsSync(bundledJava) ? bundledJava : 'java'
}

function backendJarPath() {
  if (!app.isPackaged) {
    return path.resolve(__dirname, '../../library-backend/target/library-backend-0.0.1-SNAPSHOT.jar')
  }
  return path.join(process.resourcesPath, 'backend', 'library-backend.jar')
}

function waitForBackend(timeoutMs = 30000) {
  const started = Date.now()
  return new Promise((resolve, reject) => {
    const check = () => {
      const req = http.get('http://127.0.0.1:18080/api/health', (res) => {
        res.resume()
        if (res.statusCode >= 200 && res.statusCode < 500) {
          resolve()
          return
        }
        retry()
      })
      req.on('error', retry)
      req.setTimeout(1200, () => {
        req.destroy()
        retry()
      })
    }
    const retry = () => {
      if (Date.now() - started > timeoutMs) {
        reject(new Error('后端服务启动超时，请确认 Java 运行时和 MySQL 已准备好。'))
        return
      }
      setTimeout(check, 800)
    }
    check()
  })
}

function startBackend() {
  const jar = backendJarPath()
  const java = findJavaExecutable()
  backendProcess = spawn(java, ['-jar', jar], {
    env: {
      ...process.env,
      SERVER_PORT: process.env.SERVER_PORT || '18080',
      DB_URL: process.env.DB_URL || 'jdbc:mysql://127.0.0.1:3308/library_db?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true',
      DB_USERNAME: process.env.DB_USERNAME || 'root',
      DB_PASSWORD: process.env.DB_PASSWORD || 'library_demo_root_2026',
      JWT_SECRET: process.env.JWT_SECRET || 'library-demo-jwt-secret-at-least-32-bytes-2026',
      CORS_ALLOWED_ORIGINS: process.env.CORS_ALLOWED_ORIGINS || 'http://localhost:5173,http://127.0.0.1:5173,file://*'
    },
    stdio: 'ignore',
    windowsHide: true
  })
  backendProcess.on('exit', () => {
    backendProcess = null
  })
}

async function createWindow() {
  startBackend()
  try {
    await waitForBackend()
  } catch (error) {
    await dialog.showMessageBox({
      type: 'warning',
      title: '后端未就绪',
      message: error.message,
      detail: '开发模式可先运行 library-backend；打包模式请先启动 Docker MySQL。'
    })
  }

  const win = new BrowserWindow({
    width: 1280,
    height: 820,
    minWidth: 960,
    minHeight: 640,
    title: '图书管理系统',
    webPreferences: {
      contextIsolation: true
    }
  })

  if (!app.isPackaged && process.env.ELECTRON_RENDERER_URL) {
    await win.loadURL(process.env.ELECTRON_RENDERER_URL)
  } else {
    await win.loadFile(path.join(__dirname, '../dist/index.html'))
  }
}

app.whenReady().then(createWindow)

app.on('window-all-closed', () => {
  if (backendProcess) {
    backendProcess.kill()
  }
  if (process.platform !== 'darwin') {
    app.quit()
  }
})
