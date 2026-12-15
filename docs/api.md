# 宿舍零食柜共享系统 接口清单

由运行中的后端导出 OpenAPI 3（`docs/openapi.json`），Knife4j 文档地址：<http://localhost:8080/doc.html>。
除「认证」「公共扫码」「支付回调」外，均需请求头 `Authorization: Bearer <token>`。

## 01 认证

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | 学生注册 | 否 |
| POST | `/api/auth/login` | 登录 | 否 |
| GET | `/api/auth/me` | 当前登录用户 | 否 |

## 02 公共扫码入口

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| GET | `/api/public/dorms` | 宿舍列表（注册时选择） | 否 |
| GET | `/api/public/cabinet/{token}` | 扫码进入：根据二维码 token 获取柜机与在售商品 | 否 |

## 03 商品

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| GET | `/api/products` | 柜机商品列表（含下架，管理端） | 否 |
| PUT | `/api/products` | 编辑商品 | 否 |
| POST | `/api/products` | 新增商品 | 否 |
| PUT | `/api/products/{id}/status/{status}` | 上架/下架 | 否 |
| POST | `/api/products/{id}/replenish` | 补货 | 否 |
| POST | `/api/products/{id}/adjust/{target}` | 库存盘点调整 | 否 |
| GET | `/api/products/low-stock` | 低库存商品 | 否 |

## 04 柜机

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| GET | `/api/cabinets` | 柜机列表 | 否 |
| PUT | `/api/cabinets` | 编辑柜机 | 否 |
| POST | `/api/cabinets` | 新增柜机 | 否 |
| POST | `/api/cabinets/{id}/reset-token` | 重置二维码 token | 否 |
| GET | `/api/cabinets/{id}` | 柜机详情与扫码链接 | 否 |

## 05 订单

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| POST | `/api/orders` | 创建订单 | 否 |
| POST | `/api/orders/{orderNo}/confirm` | 确认取货 | 否 |
| POST | `/api/orders/{orderNo}/cancel` | 取消未支付订单 | 否 |
| POST | `/api/orders/preview` | 下单预览（金额由后端重算） | 否 |
| GET | `/api/orders/{orderNo}` | 订单详情（含出货码） | 否 |
| GET | `/api/orders/mine` | 我的订单 | 否 |
| GET | `/api/orders/admin/page` | 管理端订单列表 | 否 |

## 06 支付

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| POST | `/api/pay/prepay` | 统一下单（返回模拟 prepay_id 与支付参数） | 否 |
| POST | `/api/pay/notify` | 支付回调（Mock 网关调用，验签+解密+幂等） | 否 |
| POST | `/api/pay/mock/{paymentNo}` | 模拟支付（触发 v3 风格回调） | 否 |
| GET | `/api/pay/{paymentNo}` | 按支付单号查询 | 否 |
| GET | `/api/pay/order/{orderNo}` | 按订单号查询支付单 | 否 |

## 07 销售统计

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| GET | `/api/stats/trend` | 日销售趋势 | 否 |
| GET | `/api/stats/top` | Top 商品 | 否 |
| GET | `/api/stats/realtime` | 实时概览（WebSocket 断线时的兜底轮询） | 否 |
| GET | `/api/stats/monthly` | 月度销售 | 否 |
| GET | `/api/stats/dashboard` | 看板汇总（今日/本月、趋势、Top 商品、状态分布） | 否 |

## 08 库存

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| GET | `/api/stock/low-stock` | 低库存商品 | 否 |
| GET | `/api/stock/flows` | 最近库存流水 | 否 |

## 09 站内信

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| POST | `/api/notices/{id}/read` | 标记已读 | 否 |
| POST | `/api/notices/read-all` | 全部已读 | 否 |
| GET | `/api/notices` | 我的通知 | 否 |
| GET | `/api/notices/unread-count` | 未读数 | 否 |

## 10 分红结算

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| GET | `/api/dividend/settlements` | 结算单列表 | 否 |
| POST | `/api/dividend/settlements` | 生成结算单 | 否 |
| POST | `/api/dividend/settlements/{id}/confirm` | 确认结算单 | 否 |
| GET | `/api/dividend/rule` | 分红规则 | 否 |
| POST | `/api/dividend/rule` | 保存分红规则 | 否 |
| GET | `/api/dividend/settlements/{id}` | 结算单详情 | 否 |
| GET | `/api/dividend/my` | 我的分红明细 | 否 |
| GET | `/api/dividend/members` | 宿舍成员与持股比例 | 否 |

## 11 AI 补货建议

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| GET | `/api/ai/replenish` | 补货建议 | 否 |

## 12 用户

| 方法 | 路径 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| POST | `/api/users/shareholder` | 新增宿舍股东成员 | 否 |
| GET | `/api/users` | 用户列表 | 否 |
