# 关键实现事实（供架构与报告使用）

## 一、数据库表（14 张，MySQL 8 / InnoDB / utf8mb4）

| 表 | 作用 | 关键字段 / 约束 |
| --- | --- | --- |
| `dorm` | 宿舍 | `building + room_no` 索引，`member_count` 冗余 |
| `sys_user` | 用户（学生/股东/管理员） | `uk_username`，`role`，`dorm_id`，逻辑删除 `deleted` |
| `dorm_member` | 宿舍成员与持股比例 | `uk_dorm_user(dorm_id,user_id)`，`share_ratio DECIMAL(6,4)` |
| `cabinet` | 柜机 | `uk_cabinet_no`、`uk_qr_token`，H5 入口 `/s/{qr_token}` |
| `product` | 商品 | `price/cost_price DECIMAL(10,2)`、`stock`、`stock_threshold`、`version` 乐观锁、`idx_cabinet`、`idx_status` |
| `biz_order` | 订单 | `uk_order_no`、状态机字段 `status`、`pickup_code`、`expire_at`、`version`，`idx_user`、`idx_cabinet_status`、`idx_pay_time` |
| `order_item` | 订单明细 | 价格 / 成本 / 名称 / 图片快照，`idx_order`、`idx_product` |
| `payment` | 支付单 | `uk_payment_no`、`uk_out_trade_no`、`transaction_id`（`MOCK_TXN` 前缀）、状态 NOTPAY/PAYING/SUCCESS/REFUND/CLOSED |
| `pay_notify_log` | 回调日志 | `uk_notify_id` 幂等，保存验签结果与解密后报文 |
| `stock_flow` | 库存流水 | `type`(SALE/REPLENISH/ADJUST)、变动前后库存、`order_no`，`idx_product_time` |
| `notification` | 站内信 | 用户或角色广播，`type`(LOW_STOCK/ORDER/...)，`idx_user_read` |
| `dividend_rule` | 分红规则 | `platform_fee_rate DECIMAL(6,4)`、周期类型 |
| `settlement` | 结算单 | `uk_dorm_period(dorm_id,period)`、销售额/成本/毛利/平台费/可分配，DRAFT/CONFIRMED |
| `settlement_item` | 分红明细 | `uk_settlement_user`、比例与金额快照 |

DDL：`docs/ddl.sql`（含字段注释与索引）；Flyway 版本：`V1__init_schema.sql`、`V2__seed_base_data.sql`、`V3__seed_orders.sql`。

## 二、接口（51 个，详见 `docs/api.md` / `docs/openapi.json`）

| 模块 | 代表接口 |
| --- | --- |
| 认证 | `POST /api/auth/login`、`POST /api/auth/register`、`GET /api/auth/me` |
| 公共扫码 | `GET /api/public/cabinet/{token}`、`GET /api/public/dorms` |
| 商品 | `GET/POST/PUT /api/products`、`PUT /api/products/{id}/status/{status}`、`POST /api/products/{id}/replenish`、`POST /api/products/{id}/adjust/{target}` |
| 柜机 | `GET/POST/PUT /api/cabinets`、`POST /api/cabinets/{id}/reset-token` |
| 订单 | `POST /api/orders/preview`、`POST /api/orders`、`GET /api/orders/mine`、`GET /api/orders/{orderNo}`、`POST /api/orders/{orderNo}/cancel|confirm`、`GET /api/orders/admin/page` |
| 支付 | `POST /api/pay/prepay`、`POST /api/pay/mock/{paymentNo}`、`POST /api/pay/notify`、`GET /api/pay/order/{orderNo}` |
| 统计 | `GET /api/stats/dashboard|trend|top|monthly|realtime` |
| 库存 | `GET /api/stock/flows`、`GET /api/stock/low-stock` |
| 分红 | `GET/POST /api/dividend/rule`、`GET/POST /api/dividend/settlements`、`GET /api/dividend/settlements/{id}`、`POST /api/dividend/settlements/{id}/confirm`、`GET /api/dividend/my` |
| AI | `GET /api/ai/replenish?days=14&leadDays=7` |
| 通知 | `GET /api/notices`、`GET /api/notices/unread-count`、`POST /api/notices/{id}/read`、`POST /api/notices/read-all` |
| WebSocket | `/ws/alerts?token=JWT`（管理员低库存告警、用户订单通知） |

## 三、技术难点与处理方式

1. **并发超卖**
   - Redis Lua 脚本一次完成「存在性判断 + 数量比较 + DECRBY」，返回 `-1` key 缺失 / `-2` 不足 / 剩余库存。
   - 数据库执行 `UPDATE product SET stock=stock-?, version=version+1 WHERE id=? AND stock>=?`，以条件更新作为最终防线。
   - Redis 预扣成功而数据库失败时，用补偿脚本 `INCRBY` 回滚 Redis，整个支付事务回滚；库存不足场景订单转 `STOCK_FAILED`、支付单转 `REFUND`。
2. **支付回调幂等与安全**
   - 时间戳 ±300s 校验 → HMAC-SHA256 验签（签名串 `timestamp\nnonce\nbody\n`）→ AES-256-GCM 解密 `resource`。
   - `pay_notify_log.notify_id` 唯一索引拦截重复通知；支付单状态与订单状态机二次校验，重复回调直接返回 SUCCESS。
   - 金额按「分」比对，防止回调金额被篡改。
3. **金额不被前端篡改**
   - 下单 DTO 仅含 `productId + quantity`；`OrderService` 重新查库定价、计算小计与总额，并把价格/成本写入明细快照。
4. **状态机一致性**
   - 订单状态：`PENDING_PAYMENT → PAID → COMPLETED`，旁路 `CANCELLED / CLOSED / STOCK_FAILED`。
   - 所有状态迁移用 `UPDATE ... WHERE status = 期望状态` 条件更新，影响行数为 0 即视为并发冲突；定时任务每分钟关闭超时未支付订单。
5. **低库存实时告警**
   - 扣减后判断 `stock <= stock_threshold`，Redis `SETNX alert:low:{productId}:{date}`（26h TTL）去重；写站内信并推送 WebSocket。
   - 管理端监听 `/ws/alerts`，弹窗 + 未读角标 + 看板自动刷新；断线 5 秒重连，另有 `/api/stats/realtime` 轮询兜底。
6. **分红金额精确性**
   - 销售额与成本取自订单明细成本快照；可分配金额按比例计算后，最后一名成员承担尾差，`结算明细金额之和 == 可分配金额`。
7. **演示数据自洽**
   - V3 脚本由固定随机种子生成 79 笔订单，并反推期初库存与补货事件，保证「库存流水最终值 == 商品当前库存」，销量统计与订单明细一致。

## 四、运行与验证事实（本沙箱实测）

- 环境：Debian 13；JDK 17.0.21（Temurin）；Maven 3.9.9；MySQL 8.0.43 二进制；Redis 8.0.2；Node 22。
- 后端启动日志：Flyway 依次执行 V1/V2/V3，`Started SnackCabinetApplication in 5.06s`，库存同步 10 个商品到 Redis。
- 主流程实测（curl）：预览金额 12.50（请求中伪造价格被忽略）→ 下单 → prepay（返回 `prepay_id` 与 `paySign`）→ 模拟支付回调 `{"code":"SUCCESS"}` → 订单 `PAID`、出货码 `677509`、支付单 `SUCCESS`；再次调用返回 `alreadyPaid: true`，库存未重复扣减。
- 告警实测：购买红牛后生成站内信「红牛 250ml 当前库存 1 件，低于阈值 6 件」，管理端 WebSocket 实时弹窗（见 `screenshots/admin-03-lowstock-alert.png`）。
- 统计实测：本月销售额 508.50、54 笔订单、低库存 2 个、待取货 3 笔；Top 商品为农夫山泉、乐事薯片、奥利奥。
- 分红实测：2026-11 销售额 229.00、成本 158.70、毛利 70.30、平台费 7.03、可分配 63.27，四人分别 18.98 / 18.98 / 12.66 / 12.65（合计 63.27）。
- 截图：`screenshots/` 下 19 张，均为 Playwright 驱动真实页面截取。

## 五、边界与声明

- 支付为 Mock 网关，使用 Mock 商户号与 HMAC 签名，交易号以 `MOCK_TXN` 开头，未接入真实微信商户，不声称产生真实交易。
- 未实现真实退款 API，退款仅为支付单状态变更记录。
- 分红为账面结算，不涉及真实资金划转。
- 本沙箱无 Docker，`docker-compose.yml` 未在本机执行；本地验证使用同版本 MySQL 8 与兼容的 Redis 8。
