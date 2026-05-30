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
  'library-backend/src/main/java/com/example/library/controller/BookCopyController.java',
  'library-backend/src/main/java/com/example/library/controller/BorrowRecordController.java',
  'library-backend/src/main/java/com/example/library/service/AuthService.java',
  'library-backend/src/main/java/com/example/library/service/BorrowService.java',
  'library-backend/src/main/java/com/example/library/dto/ReaderRegisterDTO.java',
  'library-backend/src/main/java/com/example/library/dto/BorrowCreateDTO.java',
  'library-backend/src/main/java/com/example/library/dto/BorrowActionDTO.java',
  'library-backend/src/test/java/com/example/library/service/AuthServiceTest.java',
  'library-backend/src/test/java/com/example/library/service/BorrowServiceTest.java',
  'library-backend/src/main/resources/application.yml',
  'library-backend/src/main/resources/sql/schema.sql',
  'library-backend/src/main/resources/sql/data.sql',
  'library-mysql/Dockerfile',
  'library-desktop/package.json',
  'library-desktop/electron/main.cjs',
  'library-desktop/src/App.vue',
  'library-desktop/src/router/index.js',
  'library-desktop/src/views/Register.vue',
  'library-desktop/src/utils/request.js',
  'scripts/build-win-exe.ps1',
  'docs/01-需求分析.md',
  'docs/02-系统设计.md',
  'docs/03-数据库设计.md',
  'docs/04-系统实现.md',
  'docs/05-测试和评价.md',
  'docs/06-实验总结.md',
  'docs/07-问题记录.md',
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
assert(schema.includes('reader_id BIGINT'), 'schema.sql 需要支持读者账号 reader_id 绑定')
assert(schema.includes('role IN (1, 2, 3)'), 'schema.sql 需要支持 3=读者 角色')
assert(schema.includes('fk_user_account_reader'), 'schema.sql 需要包含读者账号外键约束')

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

const borrowController = read('library-backend/src/main/java/com/example/library/controller/BorrowRecordController.java')
for (const endpoint of ['returnBook', 'renew', 'markLost', 'borrow(@Valid @RequestBody BorrowCreateDTO']) {
  assert(borrowController.includes(endpoint), `BorrowRecordController 缺少借阅业务接口: ${endpoint}`)
}

const authController = read('library-backend/src/main/java/com/example/library/controller/AuthController.java')
for (const token of ['@PostMapping("/register")', 'ReaderRegisterDTO', 'registerReader']) {
  assert(authController.includes(token), `AuthController 缺少读者注册接口内容: ${token}`)
}

const authService = read('library-backend/src/main/java/com/example/library/service/AuthService.java')
for (const token of ['@Transactional', 'registerReader', 'readerMapper.insert', 'ROLE_READER', 'getReaderId']) {
  assert(authService.includes(token), `AuthService 缺少读者注册业务逻辑: ${token}`)
}

const borrowService = read('library-backend/src/main/java/com/example/library/service/BorrowService.java')
for (const token of ['@Transactional', 'COPY_BORROWED', 'COPY_AVAILABLE', 'OperationLog', 'maxBorrowCount']) {
  assert(borrowService.includes(token), `BorrowService 缺少事务业务逻辑: ${token}`)
}

const desktopApi = read('library-desktop/src/api/index.js')
for (const api of ['registerReader', 'createBorrowRecord', 'returnBorrowRecord', 'renewBorrowRecord', 'markBorrowRecordLost', 'getAvailableCopies']) {
  assert(desktopApi.includes(api), `前端 API 缺少借阅业务函数: ${api}`)
}

const router = read('library-desktop/src/router/index.js')
assert(router.includes('/register'), '前端路由缺少读者注册页')

const registerView = read('library-desktop/src/views/Register.vue')
for (const token of ['读者自助注册', 'registerReader', 'confirmPassword']) {
  assert(registerView.includes(token), `Register.vue 缺少读者注册内容: ${token}`)
}

const docs = [
  ['docs/01-需求分析.md', ['需求分析', '系统边界', '功能需求', '读者自助注册', '还书', '续借']],
  ['docs/02-系统设计.md', ['系统设计', 'E-R', '逻辑结构设计', '物理结构设计', 'reader_id', '事务']],
  ['docs/03-数据库设计.md', ['数据库设计', '约束', '索引', '读者注册核心 SQL', '借书事务']],
  ['docs/04-系统实现.md', ['系统实现', 'SQL', '/api/auth/register', 'POST /api/borrow-records']],
  ['docs/05-测试和评价.md', ['测试', '性能', '已执行验证', '读者注册']],
  ['docs/06-实验总结.md', ['总结', '改进', '读者自助注册']],
  ['docs/07-问题记录.md', ['问题记录', 'FUNC-001', 'PKG-001', 'java.security.jgss', 'java.instrument', 'jdk.unsupported', '待最终 exe 验证']]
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
