# 宿舍零食柜共享系统（Snack Cabinet）

24 级《软件开发综合训练》选题 19：面向宿舍场景的共享零售系统。学生在宿舍柜机扫码选购，Mock 微信支付成功后拿到出货码取货；宿舍股东按比例分红；管理员通过看板掌握销售、库存与补货建议。

> 支付为 **Mock 网关**：复用微信支付 APIv3 的下单 / 回调 / 验签 / 解密 / 幂等契约，但不接入真实商户号，不产生真实交易，交易号统一以 `MOCK_TXN` 开头。

## 1. 功能范围

| 优先级 | 功能 | 实现位置 |
| --- | --- | --- |
| P0 | 登录注册、学生 / 宿舍股东 / 管理员三角色 | `/api/auth/*`、JWT + Spring Security |
| P0 | 商品上架（名称、价格、图片、库存、上下架） | 管理端「商品管理」 |
| P0 | 柜机二维码 token | 管理端「柜机与二维码」，H5 入口 `/s/{token}` |
| P0 | 扫码 → 选品 → 下单 → Mock 支付 → 出货码 → 订单查询 | H5 全流程，`/api/orders/*`、`/api/pay/*` |
| P0 | 金额由后端按商品重算，不接受前端价格 | `OrderService#preview/create` |
| P1 | 库存流水、低库存阈值提醒（站内信 + WebSocket） | `/api/stock/*`、`/ws/alerts` |
| P1 | 销售统计看板（日 / 月、Top 商品、状态分布、ECharts） | 管理端「经营看板」，`/api/stats/*` |
| P2 | 宿舍股东分红结算（规则、周期结算单、明细） | 管理端「分红结算」，`/api/dividend/*` |
| P2 | AI 补货建议（移动平均 + 线性回归 + 安全库存） | 管理端「AI 补货建议」，`/api/ai/replenish` |

## 2. 技术栈与架构

- 后端：Spring Boot 2.7.18、Spring Security + JWT、MyBatis-Plus 3.5.5、MySQL 8、Redis + Lua、Flyway、Knife4j（OpenAPI 3）
- 移动端 H5：Vue 3 + Vite 5 + Vant 4（Apple 风格视觉）
- 管理端：Vue 3 + Vite 5 + Element Plus + ECharts + qrcode
- 部署：Docker Compose 一键启动（MySQL 8 + Redis 7 + 后端 + 两个 Nginx 前端）

```
┌──────────────┐  扫码 /s/{token}   ┌──────────────┐
│  H5 (Vant)   │ ─────────────────► │              │
└──────────────┘                    │  Spring Boot │
┌──────────────┐   /api + /ws       │  :8080       │
│ Admin (EP)   │ ─────────────────► │              │
└──────────────┘                    └───┬──────┬───┘
                                        │      │
                                   MySQL 8   Redis 7
                                  (Flyway)  (库存 Lua + 告警去重)
```

## 3. 目录结构

```
snack-cabinet/
├── backend/                 # Spring Boot 后端
│   └── src/main/resources/db/migration/   # Flyway：V1 表结构、V2 基础数据、V3 订单数据
├── frontend/                # 移动 H5（Vant 4）
├── admin/                   # 管理端（Element Plus）
├── docs/
│   ├── ddl.sql              # 数据库 DDL（含字段注释与索引）
│   ├── api.md               # 接口清单（由 OpenAPI 导出整理）
│   ├── openapi.json         # OpenAPI 3 原始导出
│   ├── demo-script.md       # 3 分钟演示脚本
│   └── architecture-facts.md# 表结构 / 接口 / 技术难点摘要（供报告使用）
├── screenshots/             # 实际运行截图（H5 + 管理端）
├── docker-compose.yml
└── README.md
```

## 4. 快速启动

### 4.1 Docker Compose（推荐，目标环境）

```bash
cd snack-cabinet
docker compose up -d --build
```

| 服务 | 地址 |
| --- | --- |
| 移动端 H5 | http://localhost:5173 |
| 管理端 | http://localhost:5174 |
| 后端 API | http://localhost:8080 |
| Knife4j 文档 | http://localhost:8080/doc.html |

首次启动 MySQL 约需 20-40 秒，后端会通过 Flyway 自动建表并写入演示数据。

### 4.2 本地开发（本沙箱实际运行方式）

本沙箱没有 Docker，使用二进制方式启动 MySQL 8.0.43 与 Redis 8.0.2（协议兼容 Redis 7），实测命令：

```bash
# 1) MySQL 8（root/root123456，端口 3306，库 snack_cabinet）
mysqld --defaults-file=/path/to/my.cnf --initialize-insecure
mysqld --defaults-file=/path/to/my.cnf &
mysql -uroot -e "CREATE DATABASE snack_cabinet DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

# 2) Redis
redis-server --daemonize yes --port 6379

# 3) 后端（自动执行 Flyway）
cd backend
mvn -DskipTests package
java -jar target/snack-cabinet-1.0.0.jar

# 4) 前端
cd frontend && npm install && npm run dev   # http://localhost:5173
cd admin    && npm install && npm run dev   # http://localhost:5174
```

后端连接参数可通过环境变量覆盖：`DB_HOST / DB_PORT / DB_NAME / DB_USER / DB_PASSWORD / REDIS_HOST / REDIS_PORT / H5_BASE_URL`。

## 5. 演示账号

| 角色 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 管理员 | `admin` | `admin123` | 管理端全部功能 |
| 学生 | `student` | `123456` | 张三，扫码购买、订单、通知 |
| 宿舍股东 | `lisi` / `wangwu` / `zhaoliu` / `chenqi` | `123456` | 502 宿舍成员，比例 30/30/20/20 |

扫码入口（演示柜机）：<http://localhost:5173/s/qrc_cab502_2026>

管理端：<http://localhost:5174>

## 6. 核心实现说明

### 6.1 金额安全

- 下单预览与创建订单均只接收 `productId + quantity`，价格从 `product.price` 读取并在后端重算总额；请求里携带 `price` 会被忽略（`OrderCreateRequest` 没有价格字段）。
- 订单明细保存下单时的价格 / 成本快照，后续改价不影响历史订单与分红。

### 6.2 Mock 微信支付（对齐 v3）

1. `POST /api/pay/prepay`：创建支付单，返回 `appId / timeStamp / nonceStr / package(prepay_id=...) / signType / paySign`。
2. H5「确认支付」调用 `POST /api/pay/mock/{paymentNo}`，网关构造 `TRANSACTION.SUCCESS` 通知：AES-256-GCM 加密 `resource`，HMAC-SHA256 签名，通过 HTTP 真实回调 `/api/pay/notify`。
3. 回调侧：校验时间戳（±300s）→ 验签 → 解密 → `pay_notify_log.notify_id` 唯一索引实现幂等 → 金额比对（分）→ 状态机（仅 `PENDING_PAYMENT` 可支付）→ 扣库存 → 支付单 `SUCCESS`、订单 `PAID`、生成 6 位出货码。
4. 重复回调、重复支付均返回成功但不重复扣库存（幂等）。

### 6.3 库存：Redis Lua + 数据库条件更新

- Lua 脚本原子执行「读库存 → 判断 → DECRBY」，并发下不会出现负库存；返回 -1 表示 key 缺失、-2 表示不足。
- Redis 预扣成功后，数据库执行 `UPDATE product SET stock = stock - ? WHERE id = ? AND stock >= ?`，以条件更新兜底并递增 `version`；失败则回滚 Redis 并整单回滚。
- 支付成功但库存不足时，订单置 `STOCK_FAILED`，支付单置 `REFUND`（模拟退款），并推送站内信。
- 每次扣减写 `stock_flow`（变动前后库存、订单号），补货 / 盘点同步 Redis 与流水。

### 6.4 低库存告警

- 扣减后 `stock <= stock_threshold` 触发告警；Redis `SETNX alert:low:{productId}:{date}` 去重，避免重复刷屏。
- 告警写入 `notification`（角色广播 ADMIN）并通过原生 WebSocket `/ws/alerts?token=JWT` 实时推送，管理端右上角弹窗 + 未读角标即时更新，看板数据同步刷新。

### 6.5 销售统计与分红

- 统计口径：`status IN ('PAID','COMPLETED')` 且按下单支付时间聚合；看板提供今日 / 本月销售额、客单价、状态分布、近 14 天趋势、Top 商品。
- 分红：周期内 `销售额 − 成本(明细成本快照) = 毛利`，扣除规则中的平台服务费率得到可分配金额，按 `dorm_member.share_ratio` 归一化分配，最后一位成员承担尾差，保证合计精确等于可分配金额。

### 6.6 AI 补货建议

对每个商品取近 N 天日销量序列：

```
预测日销 = 0.6 × 近7日均销 + 0.4 × 全周期日均销 + 3 × 线性回归斜率
安全库存 = 1.65 × 日销标准差 × √提前期
建议补货 = ⌈预测日销 × 提前期 + 安全库存 − 当前库存⌉（下限 0）
```

返回均销、斜率、预测值、安全库存、建议量与中文理由文本，支持一键补货（写入 REPLENISH 流水）。

## 7. 接口与文档

- Swagger / Knife4j：<http://localhost:8080/doc.html>
- OpenAPI JSON：`docs/openapi.json`
- 接口清单：`docs/api.md`（共 51 个接口）

## 8. 截图（均来自实际运行）

| 端 | 截图 |
| --- | --- |
| H5 | `screenshots/h5-01-login.png`、`h5-02-shop.png`、`h5-03-cart.png`、`h5-04-checkout.png`、`h5-05-pay.png`、`h5-06-cashier.png`、`h5-07-pickup.png`、`h5-08-orders.png`、`h5-09-notices.png` |
| 管理端 | `screenshots/admin-01-login.png`、`admin-02-dashboard.png`、`admin-03-lowstock-alert.png`、`admin-04-products.png`、`admin-05-cabinets.png`、`admin-06-orders.png`、`admin-07-stock.png`、`admin-08-dividend.png`、`admin-09-ai.png`、`admin-10-dividend-detail.png` |

其中 `admin-03-lowstock-alert.png` 是 H5 支付成功后管理端通过 WebSocket 实时收到的低库存告警。

## 9. 演示数据

- 1 个宿舍：松园 3 号楼 502（4 名股东成员）
- 1 台柜机：CAB-502-01，二维码 token `qrc_cab502_2026`
- 10 个商品，其中卫龙辣条、红牛为低库存（用于告警演示）
- 79 笔历史订单（2026-11-24 ~ 2026-12-15），含支付单、库存流水、销量统计
- 2026-11 / 2026-12 两份分红结算单可在演示时现场重新生成

## 10. 已知限制与说明

- 支付为 Mock：使用 Mock 商户号与 HMAC-SHA256 代替商户私钥 RSA 签名，`transaction_id` 以 `MOCK_TXN` 开头，不代表真实微信交易。
- 本沙箱无 Docker，实际以 MySQL 8.0.43 + Redis 8.0.2 二进制运行验证；`docker-compose.yml` 面向标准环境编写（MySQL 8.0 / Redis 7），未在本沙箱内执行。
- 商品图片为随项目附带的本地 SVG 占位图，非网图。
- 未实现真实微信退款接口，库存不足场景以「模拟退款」记录支付单状态。
