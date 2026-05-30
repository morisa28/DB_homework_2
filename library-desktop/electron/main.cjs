const { app, BrowserWindow, dialog } = require('electron')
const { spawn } = require('node:child_process')
const fs = require('node:fs')
const path = require('node:path')
const http = require('node:http')

let backendProcess = null
let mysqlProcess = null
let mysqlRuntime = null

function resourcesPath() {
  if (app.isPackaged) {
    return process.resourcesPath
  }
  return path.resolve(__dirname, '../resources')
}

function findJavaExecutable() {
  const bundledJava = process.platform === 'win32'
    ? path.join(resourcesPath(), 'runtime', 'bin', 'java.exe')
    : path.join(resourcesPath(), 'runtime', 'bin', 'java')
  return fs.existsSync(bundledJava) ? bundledJava : 'java'
}

function backendJarPath() {
  if (!app.isPackaged) {
    return path.resolve(__dirname, '../../library-backend/target/library-backend-0.0.1-SNAPSHOT.jar')
  }
  return path.join(process.resourcesPath, 'backend', 'library-backend.jar')
}

function delay(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

function logDirectory() {
  const dir = path.join(app.getPath('userData'), 'logs')
  fs.mkdirSync(dir, { recursive: true })
  return dir
}

function logFilePath(fileName) {
  return path.join(logDirectory(), fileName)
}

function appendLog(fileName, message) {
  try {
    fs.appendFileSync(logFilePath(fileName), message, 'utf8')
  } catch {
    // Logging must never prevent the app from starting.
  }
}

function appendProcessOutput(child, fileName, label) {
  appendLog(fileName, `\n[${new Date().toISOString()}] START ${label} pid=${child.pid ?? 'unknown'}\n`)
  child.stdout?.on('data', (data) => {
    appendLog(fileName, data.toString())
  })
  child.stderr?.on('data', (data) => {
    appendLog(fileName, data.toString())
  })
  child.on('error', (error) => {
    appendLog(fileName, `\n[${new Date().toISOString()}] ERROR ${error.stack || error.message}\n`)
  })
  child.on('exit', (code, signal) => {
    appendLog(fileName, `\n[${new Date().toISOString()}] EXIT code=${code ?? ''} signal=${signal ?? ''}\n`)
  })
}

function mysqlPath(value) {
  return value.replace(/\\/g, '/')
}

function mysqlBinaries() {
  const mysqlRoot = path.join(resourcesPath(), 'mysql')
  return {
    root: mysqlRoot,
    mysqld: path.join(mysqlRoot, 'bin', process.platform === 'win32' ? 'mysqld.exe' : 'mysqld'),
    mysql: path.join(mysqlRoot, 'bin', process.platform === 'win32' ? 'mysql.exe' : 'mysql'),
    mysqladmin: path.join(mysqlRoot, 'bin', process.platform === 'win32' ? 'mysqladmin.exe' : 'mysqladmin')
  }
}

function runCommand(command, args, options = {}) {
  const timeoutMs = options.timeoutMs ?? 30000
  return new Promise((resolve, reject) => {
    const child = spawn(command, args, {
      env: options.env ?? process.env,
      windowsHide: true,
      stdio: ['pipe', 'pipe', 'pipe']
    })
    if (options.logName) {
      appendProcessOutput(child, options.logName, options.label ?? path.basename(command))
    }
    let stdout = ''
    let stderr = ''
    let settled = false
    const timer = setTimeout(() => {
      settled = true
      child.kill()
      reject(new Error(`${path.basename(command)} 执行超时`))
    }, timeoutMs)
    child.stdout.on('data', (data) => {
      stdout += data.toString()
    })
    child.stderr.on('data', (data) => {
      stderr += data.toString()
    })
    child.on('error', (error) => {
      if (settled) return
      settled = true
      clearTimeout(timer)
      reject(error)
    })
    child.on('exit', (code) => {
      if (settled) return
      settled = true
      clearTimeout(timer)
      if (code === 0) {
        resolve({ stdout, stderr })
        return
      }
      reject(new Error(`${path.basename(command)} 退出码 ${code}\n${stderr || stdout}`))
    })
    if (options.input) {
      child.stdin.end(options.input, 'utf8')
    } else {
      child.stdin.end()
    }
  })
}

function mysqlClientArgs(port, password) {
  const args = [
    '--protocol=tcp',
    '--host=127.0.0.1',
    `--port=${port}`,
    '-uroot',
    '--default-character-set=utf8mb4'
  ]
  if (password) {
    args.push(`--password=${password}`)
  }
  return args
}

async function waitForMysql(mysqladmin, port, password, timeoutMs = 45000) {
  const started = Date.now()
  while (Date.now() - started < timeoutMs) {
    try {
      await runCommand(mysqladmin, [...mysqlClientArgs(port, password), 'ping'], { timeoutMs: 2500 })
      return
    } catch {
      await delay(800)
    }
  }
  throw new Error('内置 MySQL 启动超时')
}

function mysqlConfig(baseDir, dataDir, port) {
  return [
    '[mysqld]',
    `basedir=${mysqlPath(baseDir)}`,
    `datadir=${mysqlPath(dataDir)}`,
    `port=${port}`,
    'bind-address=127.0.0.1',
    'character-set-server=utf8mb4',
    'collation-server=utf8mb4_0900_ai_ci',
    'default-time-zone=+08:00',
    'skip-log-bin',
    'mysqlx=0',
    '',
    '[client]',
    'default-character-set=utf8mb4',
    ''
  ].join('\n')
}

function sqlText() {
  const packagedSqlDir = path.join(resourcesPath(), 'sql')
  const devSqlDir = path.resolve(__dirname, '../../library-backend/src/main/resources/sql')
  const sqlDir = fs.existsSync(path.join(packagedSqlDir, 'schema.sql')) ? packagedSqlDir : devSqlDir
  return [
    fs.readFileSync(path.join(sqlDir, 'schema.sql'), 'utf8'),
    fs.readFileSync(path.join(sqlDir, 'data.sql'), 'utf8')
  ].join('\n')
}

async function runMysqlSql(mysql, port, password, sql) {
  await runCommand(mysql, mysqlClientArgs(port, password), {
    input: sql,
    timeoutMs: 120000
  })
}

function sqlString(value) {
  return value.replace(/'/g, "''")
}

async function startEmbeddedMysql() {
  if (process.env.USE_EXTERNAL_MYSQL === 'true') {
    return null
  }
  if (process.platform !== 'win32') {
    return null
  }

  const binaries = mysqlBinaries()
  if (!fs.existsSync(binaries.mysqld)) {
    if (app.isPackaged) {
      throw new Error('安装包缺少便携版 MySQL，请重新执行 Windows 打包脚本。')
    }
    return null
  }

  const port = process.env.EMBEDDED_MYSQL_PORT || '33306'
  const password = process.env.EMBEDDED_MYSQL_PASSWORD || 'library_demo_root_2026'
  const dataRoot = path.join(app.getPath('userData'), 'mysql')
  const dataDir = path.join(dataRoot, 'data')
  const configFile = path.join(dataRoot, 'my.ini')
  const initialized = fs.existsSync(path.join(dataDir, 'mysql'))

  fs.mkdirSync(dataDir, { recursive: true })
  fs.writeFileSync(configFile, mysqlConfig(binaries.root, dataDir, port), 'utf8')

  if (!initialized) {
    await runCommand(binaries.mysqld, [`--defaults-file=${configFile}`, '--initialize-insecure', '--console'], {
      timeoutMs: 120000,
      logName: 'mysql.log',
      label: 'mysqld initialize'
    })
  }

  mysqlProcess = spawn(binaries.mysqld, [`--defaults-file=${configFile}`, '--console'], {
    stdio: ['ignore', 'pipe', 'pipe'],
    windowsHide: true
  })
  appendProcessOutput(mysqlProcess, 'mysql.log', 'mysqld server')
  mysqlProcess.on('exit', () => {
    mysqlProcess = null
  })

  if (initialized) {
    await waitForMysql(binaries.mysqladmin, port, password)
  } else {
    await waitForMysql(binaries.mysqladmin, port, '')
    await runMysqlSql(
      binaries.mysql,
      port,
      '',
      `${sqlText()}\nALTER USER 'root'@'localhost' IDENTIFIED BY '${sqlString(password)}';\nFLUSH PRIVILEGES;\n`
    )
    await waitForMysql(binaries.mysqladmin, port, password)
  }

  mysqlRuntime = {
    mysqladmin: binaries.mysqladmin,
    port,
    password
  }
  return {
    DB_URL: `jdbc:mysql://127.0.0.1:${port}/library_db?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true`,
    DB_USERNAME: 'root',
    DB_PASSWORD: password
  }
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

function startBackend(databaseEnv = {}) {
  const jar = backendJarPath()
  const java = findJavaExecutable()
  appendLog('backend.log', `\n[${new Date().toISOString()}] Launching backend on port ${process.env.SERVER_PORT || '18080'}\n`)
  appendLog('backend.log', `java=${java}\njar=${jar}\n`)
  backendProcess = spawn(java, ['-jar', jar], {
    env: {
      ...process.env,
      SERVER_PORT: process.env.SERVER_PORT || '18080',
      DB_URL: process.env.DB_URL || databaseEnv.DB_URL || 'jdbc:mysql://127.0.0.1:3308/library_db?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true',
      DB_USERNAME: process.env.DB_USERNAME || databaseEnv.DB_USERNAME || 'root',
      DB_PASSWORD: process.env.DB_PASSWORD || databaseEnv.DB_PASSWORD || 'library_demo_root_2026',
      JWT_SECRET: process.env.JWT_SECRET || 'library-demo-jwt-secret-at-least-32-bytes-2026',
      CORS_ALLOWED_ORIGINS: process.env.CORS_ALLOWED_ORIGINS || 'http://localhost:5173,http://127.0.0.1:5173,file://*'
    },
    stdio: ['ignore', 'pipe', 'pipe'],
    windowsHide: true
  })
  appendProcessOutput(backendProcess, 'backend.log', 'spring boot backend')
  backendProcess.on('exit', () => {
    backendProcess = null
  })
}

async function createWindow() {
  let databaseEnv = null
  try {
    databaseEnv = await startEmbeddedMysql()
  } catch (error) {
    await dialog.showMessageBox({
      type: 'error',
      title: '内置 MySQL 启动失败',
      message: error.message,
      detail: '可删除用户数据目录中的 mysql/data 后重试；如果是首次运行，请确认安装包包含 resources/mysql。'
    })
  }

  startBackend(databaseEnv ?? {})
  try {
    await waitForBackend()
  } catch (error) {
    await dialog.showMessageBox({
      type: 'warning',
      title: '后端未就绪',
      message: error.message,
      detail: `开发模式可使用 Docker MySQL 或本机 MySQL；打包模式会优先使用内置 Java runtime 和便携版 MySQL。\n\n诊断日志目录：${logDirectory()}`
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
  if (mysqlRuntime) {
    runCommand(mysqlRuntime.mysqladmin, [...mysqlClientArgs(mysqlRuntime.port, mysqlRuntime.password), 'shutdown'], {
      timeoutMs: 5000
    }).catch(() => {
      if (mysqlProcess) {
        mysqlProcess.kill()
      }
    })
  } else if (mysqlProcess) {
    mysqlProcess.kill()
  }
  if (process.platform !== 'darwin') {
    app.quit()
  }
})
