CREATE DATABASE IF NOT EXISTS user_db;
CREATE DATABASE IF NOT EXISTS product_db;
CREATE DATABASE IF NOT EXISTS order_db;

GRANT ALL PRIVILEGES ON user_db.* TO 'ecom_user'@'%';
GRANT ALL PRIVILEGES ON product_db.* TO 'ecom_user'@'%';
GRANT ALL PRIVILEGES ON order_db.* TO 'ecom_user'@'%';
FLUSH PRIVILEGES;

USE product_db;
INSERT INTO products (name, description, price, stock_quantity, category) VALUES
('iPhone 15', 'Apple iPhone 15 128GB', 79999.00, 50, 'Electronics'),
('Samsung Galaxy S24', 'Samsung Galaxy S24 256GB', 74999.00, 40, 'Electronics'),
('Nike Air Max', 'Running shoes size 42', 8999.00, 100, 'Footwear'),
('Levi''s 501 Jeans', 'Classic fit blue jeans', 3999.00, 75, 'Clothing'),
('JBL Bluetooth Speaker', 'Portable wireless speaker', 4499.00, 60, 'Electronics');
