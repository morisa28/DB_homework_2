import { existsSync, readFileSync } from 'node:fs'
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

const requiredFiles = [
  'README.md',
  'docker-compose.yml',
  'library-backend/pom.xml',
  'library-backend/src/main/java/com/example/library/LibraryApplication.java',
  'library-backend/src/main/java/com/example/library/common/Result.java',
  'library-backend/src/main/java/com/example/library/controller/HealthController.java',
  'library-backend/src/main/java/com/example/library/controller/AuthController.java',
  'library-backend/src/main/java/com/example/library/controller/BookController.java',
  'library-backend/src/main/resources/application.yml',
  'library-backend/src/main/resources/sql/schema.sql',
  'library-backend/src/main/resources/sql/data.sql',
  'library-mysql/Dockerfile',
  'library-desktop/package.json',
  'library-desktop/electron/main.cjs',
  'library-desktop/src/App.vue',
  'library-desktop/src/router/index.js',
  'library-desktop/src/utils/request.js',
  'scripts/build-win-exe.ps1',
  'docs/01-需求分析.md',
  'docs/02-系统设计.md',
  'docs/03-数据库设计.md',
  'docs/04-系统实现.md',
  'docs/05-测试和评价.md',
  'docs/06-实验总结.md',
  'docs/presentation-outline.md'
]

for (const file of requiredFiles) {
  assert(existsSync(path.join(root, file)), `缺少必要文件: ${file}`)
}

const schema = read('library-backend/src/main/resources/sql/schema.sql')
for (const table of [
  'schema_migration_history',
  'user_account',
  'reader',
  'book_category',
  'book',
  'book_copy',
  'borrow_record',
  'operation_log'
]) {
  assert(schema.includes(`CREATE TABLE ${table}`), `schema.sql 缺少表: ${table}`)
}
assert(schema.includes('FOREIGN KEY'), 'schema.sql 需要包含外键约束')
assert(schema.includes('UNIQUE KEY'), 'schema.sql 需要包含唯一约束')
assert(schema.includes('CHECK'), 'schema.sql 需要包含 CHECK 约束')

const backendPom = read('library-backend/pom.xml')
for (const dependency of [
  'spring-boot-starter-web',
  'spring-boot-starter-validation',
  'mybatis-plus-spring-boot3-starter',
  'mysql-connector-j',
  'jjwt-api'
]) {
  assert(backendPom.includes(dependency), `pom.xml 缺少依赖: ${dependency}`)
}

const desktopPackage = JSON.parse(read('library-desktop/package.json'))
for (const script of ['dev', 'build', 'package:win']) {
  assert(desktopPackage.scripts?.[script], `desktop package.json 缺少脚本: ${script}`)
}

const docs = [
  ['docs/01-需求分析.md', ['需求分析', '系统边界', '功能需求']],
  ['docs/02-系统设计.md', ['系统设计', 'E-R', '逻辑结构设计', '物理结构设计']],
  ['docs/03-数据库设计.md', ['数据库设计', '约束', '索引']],
  ['docs/04-系统实现.md', ['系统实现', 'SQL']],
  ['docs/05-测试和评价.md', ['测试', '性能']],
  ['docs/06-实验总结.md', ['总结', '改进']]
]

for (const [file, words] of docs) {
  const content = read(file)
  for (const word of words) {
    assert(content.includes(word), `${file} 缺少关键内容: ${word}`)
  }
}

console.log(JSON.stringify({
  requiredFiles: requiredFiles.length,
  checkedTables: 8,
  docs: docs.length,
  status: 'passed'
}, null, 2))
