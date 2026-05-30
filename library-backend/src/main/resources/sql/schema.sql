SET NAMES utf8mb4;

DROP DATABASE IF EXISTS library_db;
CREATE DATABASE library_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE library_db;

CREATE TABLE schema_migration_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version VARCHAR(64) NOT NULL,
    description VARCHAR(200) NOT NULL,
    script_name VARCHAR(200) NOT NULL,
    executed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_schema_migration_version (version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据库脚本执行记录表';

CREATE TABLE user_account (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(255) NOT NULL,
    real_name VARCHAR(50) NOT NULL,
    role TINYINT NOT NULL DEFAULT 1 COMMENT '1 管理员，2 馆员，3 读者',
    reader_id BIGINT COMMENT '读者账号关联 reader.id；管理员和馆员为空',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '0 禁用，1 正常',
    session_version INT NOT NULL DEFAULT 0,
    last_login_time DATETIME,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_account_username (username),
    KEY idx_user_account_reader (reader_id),
    CONSTRAINT ck_user_account_role CHECK (role IN (1, 2, 3)),
    CONSTRAINT ck_user_account_reader_binding CHECK ((role = 3 AND reader_id IS NOT NULL) OR (role <> 3 AND reader_id IS NULL)),
    CONSTRAINT ck_user_account_status CHECK (status IN (0, 1)),
    CONSTRAINT ck_user_account_session_version CHECK (session_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

CREATE TABLE reader (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    reader_no VARCHAR(32) NOT NULL,
    name VARCHAR(50) NOT NULL,
    gender TINYINT COMMENT '0 女，1 男，2 未填写',
    phone VARCHAR(20),
    department VARCHAR(100),
    status TINYINT NOT NULL DEFAULT 1 COMMENT '0 停用，1 正常',
    max_borrow_count INT NOT NULL DEFAULT 5,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_reader_no (reader_no),
    UNIQUE KEY uk_reader_phone (phone),
    KEY idx_reader_name (name),
    KEY idx_reader_status (status),
    CONSTRAINT ck_reader_gender CHECK (gender IS NULL OR gender IN (0, 1, 2)),
    CONSTRAINT ck_reader_status CHECK (status IN (0, 1)),
    CONSTRAINT ck_reader_max_borrow CHECK (max_borrow_count > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='读者表';

ALTER TABLE user_account
    ADD CONSTRAINT fk_user_account_reader FOREIGN KEY (reader_id) REFERENCES reader(id);

CREATE TABLE book_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_book_category_name (name),
    KEY idx_book_category_status_sort (status, sort_order),
    CONSTRAINT ck_book_category_status CHECK (status IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书分类表';

CREATE TABLE book (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    isbn VARCHAR(32) NOT NULL,
    title VARCHAR(200) NOT NULL,
    author VARCHAR(100) NOT NULL,
    publisher VARCHAR(100),
    publish_year INT,
    category_id BIGINT NOT NULL,
    price DECIMAL(10,2) DEFAULT 0,
    location VARCHAR(100),
    status TINYINT NOT NULL DEFAULT 1 COMMENT '0 停用，1 可用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_book_isbn (isbn),
    KEY idx_book_title (title),
    KEY idx_book_author (author),
    KEY idx_book_category (category_id),
    KEY idx_book_status (status),
    CONSTRAINT fk_book_category FOREIGN KEY (category_id) REFERENCES book_category(id),
    CONSTRAINT ck_book_publish_year CHECK (publish_year IS NULL OR publish_year BETWEEN 1000 AND 2999),
    CONSTRAINT ck_book_price CHECK (price >= 0),
    CONSTRAINT ck_book_status CHECK (status IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书书目表';

CREATE TABLE book_copy (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    copy_no VARCHAR(64) NOT NULL,
    book_id BIGINT NOT NULL,
    status TINYINT NOT NULL DEFAULT 1 COMMENT '0 报废，1 在馆，2 借出，3 遗失',
    shelf_code VARCHAR(50),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_book_copy_no (copy_no),
    KEY idx_book_copy_book (book_id),
    KEY idx_book_copy_status (status),
    CONSTRAINT fk_book_copy_book FOREIGN KEY (book_id) REFERENCES book(id),
    CONSTRAINT ck_book_copy_status CHECK (status IN (0, 1, 2, 3))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='馆藏副本表';

CREATE TABLE borrow_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    borrow_no VARCHAR(64) NOT NULL,
    reader_id BIGINT NOT NULL,
    copy_id BIGINT NOT NULL,
    operator_id BIGINT NOT NULL,
    borrow_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    due_time DATETIME NOT NULL,
    return_time DATETIME,
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0 借阅中，1 已归还，2 逾期，3 遗失',
    remark VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_borrow_no (borrow_no),
    KEY idx_borrow_reader_status (reader_id, status),
    KEY idx_borrow_copy_status (copy_id, status),
    KEY idx_borrow_due_time (due_time),
    CONSTRAINT fk_borrow_reader FOREIGN KEY (reader_id) REFERENCES reader(id),
    CONSTRAINT fk_borrow_copy FOREIGN KEY (copy_id) REFERENCES book_copy(id),
    CONSTRAINT fk_borrow_operator FOREIGN KEY (operator_id) REFERENCES user_account(id),
    CONSTRAINT ck_borrow_status CHECK (status IN (0, 1, 2, 3))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='借阅记录表';

CREATE TABLE operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    operator_id BIGINT NOT NULL,
    operator_username VARCHAR(50) NOT NULL,
    module VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    target_id BIGINT,
    target_name VARCHAR(200),
    remark VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_operation_time (create_time),
    KEY idx_operation_operator (operator_id, create_time),
    KEY idx_operation_module_action (module, action, create_time),
    CONSTRAINT fk_operation_user FOREIGN KEY (operator_id) REFERENCES user_account(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统操作审计日志表';
