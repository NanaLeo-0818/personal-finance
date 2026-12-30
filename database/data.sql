-- B模块：收支记录模拟测试数据
-- 使用前请先通过系统注册 finance_demo_b 测试账号
-- 不删除已有数据，重复执行时不重复插入同一条测试记录

USE personal_finance;

SET @demo_user_id = (
    SELECT id FROM users
    WHERE username = 'finance_demo_b'
);

START TRANSACTION;

-- 创建临时测试数据表
DROP TEMPORARY TABLE IF EXISTS demo_seed_b;

CREATE TEMPORARY TABLE demo_seed_b (
    type VARCHAR(10),
    category_name VARCHAR(50),
    amount DECIMAL(12,2),
    record_date DATE,
    remark VARCHAR(255)
);

-- 准备模拟收支记录
INSERT INTO demo_seed_b VALUES
('INCOME', '生活费', 2000.00, '2026-12-01', 'B测试01-本月生活费'),
('EXPENSE', '餐饮', 30.00, '2026-12-05', 'B测试02-食堂午餐'),
('EXPENSE', '交通', 8.00, '2026-12-08', 'B测试03-地铁出行'),
('EXPENSE', '学习', 68.00, '2026-12-10', 'B测试04-购买教材'),
('EXPENSE', '购物', 129.00, '2026-12-15', 'B测试05-购买日用品'),
('INCOME', '兼职收入', 500.00, '2026-12-18', 'B测试06-兼职所得'),
('EXPENSE', '娱乐', 45.00, '2026-12-20', 'B测试07-看电影'),
('EXPENSE', '餐饮', 85.00, '2026-12-25', 'B测试08-朋友聚餐');

-- 添加尚不存在的分类
INSERT INTO categories (user_id, name, type)
SELECT DISTINCT @demo_user_id, d.category_name, d.type
FROM demo_seed_b d
WHERE @demo_user_id IS NOT NULL
AND NOT EXISTS (
    SELECT 1 FROM categories c
    WHERE c.user_id = @demo_user_id
      AND c.name = d.category_name
      AND c.type = d.type
);

-- 添加收支记录
INSERT INTO records
(user_id, category_id, type, amount, record_date, remark, source)
SELECT @demo_user_id, c.id, d.type, d.amount,
       d.record_date, d.remark, 'MANUAL'
FROM demo_seed_b d
JOIN categories c
    ON c.name = d.category_name
    AND c.type = d.type
    AND c.user_id = @demo_user_id
WHERE NOT EXISTS (
    SELECT 1 FROM records r
    WHERE r.user_id = @demo_user_id
      AND r.remark = d.remark
);

DROP TEMPORARY TABLE demo_seed_b;

COMMIT;

-- 检查测试数据
SELECT @demo_user_id AS demo_user_id;

SELECT type, COUNT(*) AS record_count,
       SUM(amount) AS total_amount
FROM records
WHERE user_id = @demo_user_id
  AND remark LIKE 'B测试%'
GROUP BY type;