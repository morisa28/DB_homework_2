import { readFileSync } from 'node:fs'
import path from 'node:path'

const root = path.resolve(new URL('..', import.meta.url).pathname)

function read(relativePath) {
  return readFileSync(path.join(root, relativePath), 'utf8')
}

function assert(condition, message) {
  if (!condition) {
    throw new Error(message)
  }
}

const desktopPackage = JSON.parse(read('library-desktop/package.json'))
const extraResources = JSON.stringify(desktopPackage.build?.extraResources ?? [])
for (const resource of ['backend', 'runtime', 'mysql', 'sql']) {
  assert(extraResources.includes(`"to":"${resource}"`), `package.json 未打包 ${resource} 资源`)
}

const electronMain = read('library-desktop/electron/main.cjs')
for (const token of [
  'mysqlProcess',
  'startEmbeddedMysql',
  'waitForMysql',
  'EMBEDDED_MYSQL_PORT',
  'resourcesPath',
  'path.join(resourcesPath(), \'sql\')',
  'path.join(resourcesPath(), \'mysql\')'
]) {
  assert(electronMain.includes(token), `Electron 主进程缺少内置 MySQL 逻辑: ${token}`)
}

const buildScript = read('scripts/build-win-exe.ps1')
for (const token of [
  'MysqlZipUrl',
  'MysqlZipPath',
  'SkipMysqlBundle',
  'java.security.jgss',
  'java.instrument',
  'jdk.unsupported',
  'resources/mysql',
  'resources/sql',
  'mysqld.exe',
  'mysqladmin.exe'
]) {
  assert(buildScript.includes(token), `Windows 打包脚本缺少便携 MySQL 支持: ${token}`)
}

for (const token of ['logs', 'backend.log', 'mysql.log', 'appendProcessOutput']) {
  assert(electronMain.includes(token), `Electron 主进程缺少启动诊断日志: ${token}`)
}

const readme = read('README.md')
for (const phrase of ['内置 Java runtime', '便携版 MySQL', '无需 Docker Desktop']) {
  assert(readme.includes(phrase), `README 缺少说明: ${phrase}`)
}

console.log(JSON.stringify({
  embeddedRuntime: true,
  status: 'passed'
}, null, 2))
