-- =============================================================
-- 宿舍零食柜共享系统 - 演示基础数据 (V2)
-- 演示账号密码：admin/admin123，其余账号 123456
-- =============================================================

INSERT INTO dorm (id, name, building, room_no, member_count)
VALUES (1, '松园3号楼502', '松园3号楼', '502', 4);

-- 密码为 BCrypt(10) 哈希，明文见 README 演示账号
INSERT INTO sys_user (id, username, password, nickname, phone, role, dorm_id, status)
VALUES (1, 'admin', '$2a$10$y6aFDm9meSqPo2i8/EE2P.eYdPN0HnS6JaScB9q.HabYAnzUfpeUW', '系统管理员', '13800000000', 'ADMIN', NULL, 1),
       (2, 'student', '$2a$10$PYCB6T3d0LE3icQfrCjW0OkZH7LCY0LXDmqmdCMa1aCJhnKHOQo6W', '张三', '13800000001', 'STUDENT', 1, 1),
       (3, 'lisi', '$2a$10$PYCB6T3d0LE3icQfrCjW0OkZH7LCY0LXDmqmdCMa1aCJhnKHOQo6W', '李四', '13800000002', 'SHAREHOLDER', 1, 1),
       (4, 'wangwu', '$2a$10$PYCB6T3d0LE3icQfrCjW0OkZH7LCY0LXDmqmdCMa1aCJhnKHOQo6W', '王五', '13800000003', 'SHAREHOLDER', 1, 1),
       (5, 'zhaoliu', '$2a$10$PYCB6T3d0LE3icQfrCjW0OkZH7LCY0LXDmqmdCMa1aCJhnKHOQo6W', '赵六', '13800000004', 'SHAREHOLDER', 1, 1),
       (6, 'chenqi', '$2a$10$PYCB6T3d0LE3icQfrCjW0OkZH7LCY0LXDmqmdCMa1aCJhnKHOQo6W', '陈七', '13800000005', 'SHAREHOLDER', 1, 1);

INSERT INTO dorm_member (dorm_id, user_id, share_ratio)
VALUES (1, 3, 0.3000),
       (1, 4, 0.3000),
       (1, 5, 0.2000),
       (1, 6, 0.2000);

INSERT INTO cabinet (id, cabinet_no, name, dorm_id, location, qr_token, status)
VALUES (1, 'CAB-502-01', '502 宿舍零食柜', 1, '松园3号楼502 门后', 'qrc_cab502_2026', 1);

INSERT INTO product (id, cabinet_id, name, category, price, cost_price, stock, stock_threshold, image_url, description, status, sales_count)
VALUES (1, 1, '可口可乐 330ml', '饮料', 3.00, 2.10, 24, 6, '/images/coke.svg', '冰镇可乐，快乐水', 1, 0),
       (2, 1, '乐事薯片 原味 70g', '膨化', 5.50, 4.00, 18, 5, '/images/chips.svg', '经典原味薯片', 1, 0),
       (3, 1, '奥利奥 原味 97g', '饼干', 6.00, 4.50, 15, 5, '/images/oreo.svg', '扭一扭泡一泡', 1, 0),
       (4, 1, '农夫山泉 550ml', '饮料', 2.00, 1.10, 40, 10, '/images/water.svg', '天然饮用水', 1, 0),
       (5, 1, '康师傅红烧牛肉面', '泡面', 4.50, 3.30, 12, 5, '/images/noodle.svg', '宿舍夜宵首选', 1, 0),
       (6, 1, '士力架 51g', '巧克力', 4.00, 2.80, 20, 5, '/images/snickers.svg', '横扫饥饿', 1, 0),
       (7, 1, '旺仔牛奶 245ml', '乳饮', 4.50, 3.20, 16, 5, '/images/milk.svg', '再看我就把你喝掉', 1, 0),
       (8, 1, '卫龙辣条 68g', '零食', 3.50, 2.20, 3, 8, '/images/latiao.svg', '宿舍解馋神器', 1, 0),
       (9, 1, '红牛 250ml', '功能饮料', 6.50, 5.00, 2, 6, '/images/redbull.svg', '困了累了来一罐', 1, 0),
       (10, 1, '蒙牛纯甄 200g', '乳饮', 5.00, 3.60, 14, 5, '/images/yogurt.svg', '常温酸牛奶', 1, 0);

INSERT INTO dividend_rule (dorm_id, name, platform_fee_rate, period_type, status, remark)
VALUES (1, '502 宿舍月度分红规则', 0.1000, 'MONTHLY', 1, '毛利扣除 10% 平台服务费后按成员比例分配');
