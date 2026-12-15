-- ============================================================
-- 宿舍零食柜共享系统 数据库 DDL（MySQL 8.0）
-- 与 Flyway 迁移脚本 V1__init_schema.sql 完全一致
-- 演示数据见 V2__seed_base_data.sql / V3__seed_orders.sql
-- ============================================================

-- =============================================================
-- 宿舍零食柜共享系统 - 初始化表结构 (V1)
-- 数据库: MySQL 8.0 / InnoDB / utf8mb4
-- 说明: 金额统一使用 DECIMAL(10,2)，时间统一 DATETIME（Asia/Shanghai）
-- =============================================================

CREATE TABLE IF NOT EXISTS dorm (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '宿舍ID',
    name        VARCHAR(64)  NOT NULL COMMENT '宿舍名称，如 松园3号楼502',
    building    VARCHAR(64)  NOT NULL COMMENT '楼栋',
    room_no     VARCHAR(16)  NOT NULL COMMENT '房间号',
    member_count INT         NOT NULL DEFAULT 0 COMMENT '成员数量（冗余统计）',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_building_room (building, room_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='宿舍';

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username    VARCHAR(32)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
    nickname    VARCHAR(32)  NOT NULL COMMENT '昵称',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    role        VARCHAR(16)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色: STUDENT 学生 / SHAREHOLDER 宿舍股东成员 / ADMIN 管理员',
    dorm_id     BIGINT       DEFAULT NULL COMMENT '所属宿舍（股东成员必填）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 1 正常 0 禁用',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0 未删除 1 已删除',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_role (role),
    KEY idx_dorm (dorm_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户（学生/股东成员/管理员）';

CREATE TABLE IF NOT EXISTS dorm_member (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    dorm_id     BIGINT       NOT NULL COMMENT '宿舍ID',
    user_id     BIGINT       NOT NULL COMMENT '用户ID',
    share_ratio DECIMAL(6, 4) NOT NULL DEFAULT 0.0000 COMMENT '分红比例（同一宿舍合计应为1）',
    joined_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dorm_user (dorm_id, user_id),
    KEY idx_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='宿舍成员及分红比例';

CREATE TABLE IF NOT EXISTS cabinet (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '柜机ID',
    cabinet_no  VARCHAR(32)  NOT NULL COMMENT '柜机编号',
    name        VARCHAR(64)  NOT NULL COMMENT '柜机名称',
    dorm_id     BIGINT       NOT NULL COMMENT '所属宿舍ID',
    location    VARCHAR(128) NOT NULL COMMENT '摆放位置',
    qr_token    VARCHAR(64)  NOT NULL COMMENT '二维码令牌（H5 扫码入口 /s/{qrToken}）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 1 启用 0 停用',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_cabinet_no (cabinet_no),
    UNIQUE KEY uk_qr_token (qr_token),
    KEY idx_dorm (dorm_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='零食柜机';

CREATE TABLE IF NOT EXISTS product (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '商品ID',
    cabinet_id      BIGINT        NOT NULL COMMENT '所属柜机ID',
    name            VARCHAR(64)   NOT NULL COMMENT '商品名称',
    category        VARCHAR(32)   NOT NULL DEFAULT '零食' COMMENT '分类',
    price           DECIMAL(10, 2) NOT NULL COMMENT '售价（元，后端唯一定价来源）',
    cost_price      DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '成本价（元），用于毛利与分红',
    stock           INT           NOT NULL DEFAULT 0 COMMENT '当前库存',
    stock_threshold INT           NOT NULL DEFAULT 5 COMMENT '低库存阈值',
    image_url       VARCHAR(255)  DEFAULT NULL COMMENT '商品图片',
    description     VARCHAR(255)  DEFAULT NULL COMMENT '商品描述',
    status          TINYINT       NOT NULL DEFAULT 1 COMMENT '上下架: 1 上架 0 下架',
    sales_count     INT           NOT NULL DEFAULT 0 COMMENT '累计销量（冗余统计）',
    version         INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted         TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_cabinet (cabinet_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='商品';

CREATE TABLE IF NOT EXISTS biz_order (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    order_no     VARCHAR(40)   NOT NULL COMMENT '业务订单号',
    user_id      BIGINT        NOT NULL COMMENT '下单用户ID',
    cabinet_id   BIGINT        NOT NULL COMMENT '柜机ID',
    dorm_id      BIGINT        NOT NULL COMMENT '宿舍ID（冗余，便于统计分红）',
    total_amount DECIMAL(10, 2) NOT NULL COMMENT '订单总金额（后端按商品重算）',
    item_count   INT           NOT NULL COMMENT '商品件数',
    status       VARCHAR(24)   NOT NULL COMMENT '状态: PENDING_PAYMENT/PAID/STOCK_FAILED/CANCELLED/COMPLETED/CLOSED',
    pickup_code  VARCHAR(8)    DEFAULT NULL COMMENT '出货码（支付成功后生成）',
    expire_at    DATETIME      NOT NULL COMMENT '支付超时时间',
    pay_time     DATETIME      DEFAULT NULL COMMENT '支付成功时间',
    finish_time  DATETIME      DEFAULT NULL COMMENT '取货完成时间',
    remark       VARCHAR(255)  DEFAULT NULL COMMENT '备注',
    version      INT           NOT NULL DEFAULT 0 COMMENT '状态机版本号（乐观锁）',
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user (user_id, created_at),
    KEY idx_cabinet_status (cabinet_id, status),
    KEY idx_pay_time (pay_time),
    KEY idx_pickup_code (pickup_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='订单';

CREATE TABLE IF NOT EXISTS order_item (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id      BIGINT        NOT NULL COMMENT '订单ID',
    order_no      VARCHAR(40)   NOT NULL COMMENT '订单号（冗余）',
    product_id    BIGINT        NOT NULL COMMENT '商品ID',
    product_name  VARCHAR(64)   NOT NULL COMMENT '下单时商品名称快照',
    product_image VARCHAR(255)  DEFAULT NULL COMMENT '下单时图片快照',
    price         DECIMAL(10, 2) NOT NULL COMMENT '下单时单价快照',
    cost_price    DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '下单时成本价快照',
    quantity      INT           NOT NULL COMMENT '数量',
    amount        DECIMAL(10, 2) NOT NULL COMMENT '小计金额',
    PRIMARY KEY (id),
    KEY idx_order (order_id),
    KEY idx_product (product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='订单明细';

CREATE TABLE IF NOT EXISTS payment (
    id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '支付单ID',
    payment_no     VARCHAR(40)   NOT NULL COMMENT '支付单号',
    order_id       BIGINT        NOT NULL COMMENT '订单ID',
    order_no       VARCHAR(40)   NOT NULL COMMENT '订单号',
    channel        VARCHAR(24)   NOT NULL DEFAULT 'WECHAT_MOCK' COMMENT '渠道: WECHAT_MOCK（模拟网关）',
    out_trade_no   VARCHAR(40)   NOT NULL COMMENT '商户订单号（对齐微信 v3 out_trade_no）',
    transaction_id VARCHAR(64)   DEFAULT NULL COMMENT '模拟交易号，形如 MOCK_TXN_xxx（非真实微信交易号）',
    prepay_id      VARCHAR(80)   DEFAULT NULL COMMENT '模拟 prepay_id',
    amount         DECIMAL(10, 2) NOT NULL COMMENT '支付金额（分转元前的业务金额）',
    status         VARCHAR(20)   NOT NULL COMMENT 'NOTPAY/PAYING/SUCCESS/REFUND/CLOSED',
    paid_at        DATETIME      DEFAULT NULL COMMENT '支付成功时间',
    created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_no (payment_no),
    UNIQUE KEY uk_out_trade_no (out_trade_no),
    KEY idx_order (order_id),
    KEY idx_transaction (transaction_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='支付单（Mock 微信支付）';

CREATE TABLE IF NOT EXISTS pay_notify_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    notify_id   VARCHAR(64)  NOT NULL COMMENT '回调通知ID，用于幂等',
    event_type  VARCHAR(32)  NOT NULL COMMENT '事件类型 TRANSACTION.SUCCESS',
    out_trade_no VARCHAR(40) NOT NULL COMMENT '商户订单号',
    verified    TINYINT      NOT NULL DEFAULT 0 COMMENT '验签是否通过',
    body        TEXT         COMMENT '解密后的通知报文',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_notify_id (notify_id),
    KEY idx_out_trade_no (out_trade_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='支付回调日志（验签与幂等留痕）';

CREATE TABLE IF NOT EXISTS stock_flow (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '流水ID',
    product_id   BIGINT       NOT NULL COMMENT '商品ID',
    cabinet_id   BIGINT       NOT NULL COMMENT '柜机ID',
    type         VARCHAR(16)  NOT NULL COMMENT '类型: SALE 销售 / REPLENISH 补货 / ADJUST 调整 / RESTORE 回滚',
    change_qty   INT          NOT NULL COMMENT '变动数量（正数增加，负数减少）',
    before_stock INT          NOT NULL COMMENT '变动前库存',
    after_stock  INT          NOT NULL COMMENT '变动后库存',
    order_no     VARCHAR(40)  DEFAULT NULL COMMENT '关联订单号',
    operator     VARCHAR(32)  NOT NULL DEFAULT 'system' COMMENT '操作人',
    remark       VARCHAR(255) DEFAULT NULL COMMENT '备注',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_product_time (product_id, created_at),
    KEY idx_type (type),
    KEY idx_order_no (order_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='库存流水';

CREATE TABLE IF NOT EXISTS notification (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '通知ID',
    user_id     BIGINT       DEFAULT NULL COMMENT '接收用户ID，NULL 表示广播给某角色',
    role_target VARCHAR(16)  DEFAULT NULL COMMENT '角色广播: ADMIN/SHAREHOLDER/STUDENT',
    type        VARCHAR(24)  NOT NULL COMMENT '类型: LOW_STOCK/ORDER/PAYMENT/SYSTEM',
    title       VARCHAR(128) NOT NULL COMMENT '标题',
    content     VARCHAR(512) NOT NULL COMMENT '内容',
    ref_type    VARCHAR(24)  DEFAULT NULL COMMENT '关联业务类型',
    ref_id      BIGINT       DEFAULT NULL COMMENT '关联业务ID',
    read_flag   TINYINT      NOT NULL DEFAULT 0 COMMENT '已读: 0 未读 1 已读',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_read (user_id, read_flag),
    KEY idx_type_time (type, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='站内信';

CREATE TABLE IF NOT EXISTS dividend_rule (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '规则ID',
    dorm_id           BIGINT       NOT NULL COMMENT '宿舍ID',
    name              VARCHAR(64)  NOT NULL COMMENT '规则名称',
    platform_fee_rate DECIMAL(6, 4) NOT NULL DEFAULT 0.1000 COMMENT '平台抽成比例',
    period_type       VARCHAR(16)  NOT NULL DEFAULT 'MONTHLY' COMMENT '结算周期: MONTHLY',
    status            TINYINT      NOT NULL DEFAULT 1 COMMENT '启用状态',
    remark            VARCHAR(255) DEFAULT NULL COMMENT '备注',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_dorm (dorm_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='分红规则';

CREATE TABLE IF NOT EXISTS settlement (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '结算单ID',
    settlement_no VARCHAR(40)   NOT NULL COMMENT '结算单号',
    dorm_id       BIGINT        NOT NULL COMMENT '宿舍ID',
    period        VARCHAR(16)   NOT NULL COMMENT '结算周期 yyyy-MM',
    revenue       DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '周期销售额',
    cost          DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '周期商品成本',
    gross_profit  DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '毛利 = 销售额 - 成本',
    platform_fee  DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '平台抽成',
    distributable DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '可分配金额',
    member_count  INT           NOT NULL DEFAULT 0 COMMENT '参与分红人数',
    order_count   INT           NOT NULL DEFAULT 0 COMMENT '统计订单数',
    status        VARCHAR(16)   NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT 草稿 / CONFIRMED 已确认',
    remark        VARCHAR(255)  DEFAULT NULL COMMENT '备注',
    created_by    VARCHAR(32)   NOT NULL DEFAULT 'admin' COMMENT '创建人',
    confirmed_at  DATETIME      DEFAULT NULL COMMENT '确认时间',
    created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_settlement_no (settlement_no),
    UNIQUE KEY uk_dorm_period (dorm_id, period),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='分红结算单';

CREATE TABLE IF NOT EXISTS settlement_item (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '明细ID',
    settlement_id BIGINT        NOT NULL COMMENT '结算单ID',
    user_id       BIGINT        NOT NULL COMMENT '成员用户ID',
    nickname      VARCHAR(32)   NOT NULL COMMENT '成员昵称快照',
    share_ratio   DECIMAL(6, 4) NOT NULL COMMENT '分红比例快照',
    amount        DECIMAL(10, 2) NOT NULL COMMENT '分红金额',
    remark        VARCHAR(255)  DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (id),
    UNIQUE KEY uk_settlement_user (settlement_id, user_id),
    KEY idx_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='分红明细';
