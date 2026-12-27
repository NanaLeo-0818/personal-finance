CREATE TABLE IF NOT EXISTS users (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 username VARCHAR(50) NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL
);
CREATE TABLE IF NOT EXISTS categories (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 name VARCHAR(50) NOT NULL,
 type VARCHAR(10) NOT NULL,
 UNIQUE (user_id, type, name),
 FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS recurring_rules (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 category_id BIGINT NOT NULL,
 type VARCHAR(10) NOT NULL,
 amount DECIMAL(12,2) NOT NULL,
 day_of_month TINYINT NOT NULL,
 start_month DATE NOT NULL,
 last_generated_month DATE,
 remark VARCHAR(255) NOT NULL DEFAULT '',
 active BOOLEAN NOT NULL DEFAULT TRUE,
 FOREIGN KEY (user_id) REFERENCES users(id),
 FOREIGN KEY (category_id) REFERENCES categories(id)
);
CREATE TABLE IF NOT EXISTS records (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 category_id BIGINT NOT NULL,
 type VARCHAR(10) NOT NULL,
 amount DECIMAL(12,2) NOT NULL,
 record_date DATE NOT NULL,
 remark VARCHAR(255) NOT NULL DEFAULT '',
 source VARCHAR(10) NOT NULL DEFAULT 'MANUAL',
 FOREIGN KEY (user_id) REFERENCES users(id),
 FOREIGN KEY (category_id) REFERENCES categories(id)
);
CREATE TABLE IF NOT EXISTS budgets (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 category_id BIGINT NOT NULL,
 budget_month DATE NOT NULL,
 amount DECIMAL(12,2) NOT NULL,
 UNIQUE (user_id, category_id, budget_month),
 FOREIGN KEY (user_id) REFERENCES users(id),
 FOREIGN KEY (category_id) REFERENCES categories(id)
);
