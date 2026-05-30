SET NAMES utf8mb4;

USE library_db;

INSERT INTO schema_migration_history (version, description, script_name) VALUES
('2026.05.30.001', '初始化图书管理系统数据库结构和演示数据', 'schema.sql,data.sql');

INSERT INTO user_account (id, username, password, real_name, role, status) VALUES
(1, 'admin', '$2b$10$3wbeAJ45zZxPYxX9hflyC.c2X2RdaIPU5LOVjhsvn8PoOs4DieAyq', '系统管理员', 1, 1),
(2, 'librarian', '$2b$10$I2H.L0Aze3ocrGLq7zsCG.8XMHuRWm6vcAvrmDMnlQRqOPWHRtpfC', '值班馆员', 2, 1);

INSERT INTO reader (id, reader_no, name, gender, phone, department, status, max_borrow_count) VALUES
(1, 'R20260001', '张同学', 1, '13900000000', '计算机学院', 1, 5),
(2, 'R20260002', '李同学', 0, '13800000000', '外国语学院', 1, 5),
(3, 'R20260003', '王老师', 1, '13700000000', '数据库教研室', 1, 8);

INSERT INTO book_category (id, name, sort_order, status) VALUES
(1, '数据库与信息系统', 1, 1),
(2, '程序设计', 2, 1),
(3, '文学与通识', 3, 1),
(4, '工具书', 4, 1);

INSERT INTO book (id, isbn, title, author, publisher, publish_year, category_id, price, location, status) VALUES
(1, '9787111213826', '数据库系统概念', 'Abraham Silberschatz', '机械工业出版社', 2021, 1, 99.00, 'A-01-01', 1),
(2, '9787302423287', 'MySQL数据库应用教程', '数据库课程组', '清华大学出版社', 2022, 1, 49.80, 'A-01-02', 1),
(3, '9787115546081', 'Java核心技术', 'Cay S. Horstmann', '人民邮电出版社', 2020, 2, 128.00, 'B-02-01', 1),
(4, '9787111128069', '算法导论', 'Thomas H. Cormen', '机械工业出版社', 2019, 2, 138.00, 'B-02-02', 1),
(5, '9787020002207', '红楼梦', '曹雪芹', '人民文学出版社', 2018, 3, 59.00, 'C-03-01', 1),
(6, '9787100170932', '现代汉语词典', '中国社会科学院语言研究所', '商务印书馆', 2020, 4, 109.00, 'D-04-01', 1);

INSERT INTO book_copy (id, copy_no, book_id, status, shelf_code) VALUES
(1, 'C-DB-0001', 1, 2, 'A-01-01'),
(2, 'C-DB-0002', 1, 1, 'A-01-01'),
(3, 'C-DB-0003', 2, 1, 'A-01-02'),
(4, 'C-JAVA-0001', 3, 2, 'B-02-01'),
(5, 'C-ALG-0001', 4, 1, 'B-02-02'),
(6, 'C-LIT-0001', 5, 1, 'C-03-01'),
(7, 'C-DICT-0001', 6, 1, 'D-04-01');

INSERT INTO borrow_record (id, borrow_no, reader_id, copy_id, operator_id, borrow_time, due_time, return_time, status, remark) VALUES
(1, 'B202605300001', 1, 1, 2, '2026-05-20 09:00:00', '2026-06-19 23:59:59', NULL, 0, '课程参考书借阅'),
(2, 'B202605300002', 3, 4, 2, '2026-05-10 14:20:00', '2026-06-09 23:59:59', NULL, 0, '教学备课使用'),
(3, 'B202605300003', 2, 6, 2, '2026-04-01 10:00:00', '2026-05-01 23:59:59', '2026-04-20 16:30:00', 1, '按期归还');

INSERT INTO operation_log (operator_id, operator_username, module, action, target_id, target_name, remark) VALUES
(1, 'admin', 'SYSTEM', 'INIT_DATA', NULL, NULL, '初始化图书管理系统演示数据');
