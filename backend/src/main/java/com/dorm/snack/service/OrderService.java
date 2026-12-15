package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dorm.snack.common.BizException;
import com.dorm.snack.dto.OrderCreateRequest;
import com.dorm.snack.entity.BizOrder;
import com.dorm.snack.entity.Cabinet;
import com.dorm.snack.entity.OrderItem;
import com.dorm.snack.entity.Payment;
import com.dorm.snack.entity.Product;
import com.dorm.snack.mapper.BizOrderMapper;
import com.dorm.snack.mapper.OrderItemMapper;
import com.dorm.snack.mapper.PaymentMapper;
import com.dorm.snack.mapper.ProductMapper;
import com.dorm.snack.security.LoginUser;
import com.dorm.snack.vo.OrderDetailVO;
import com.dorm.snack.vo.OrderPreviewVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderService {

    private final BizOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final PaymentMapper paymentMapper;
    private final CabinetService cabinetService;
    private final StockService stockService;

    @Value("${app.pay.order-expire-minutes:15}")
    private int expireMinutes;

    /**
     * 下单前预览：金额完全由后端按数据库商品价格重算，前端传入的价格一律忽略。
     */
    public OrderPreviewVO preview(LoginUser user, OrderCreateRequest req) {
        Cabinet cabinet = resolveCabinet(req);
        List<Product> products = loadProducts(req, cabinet);
        OrderPreviewVO vo = new OrderPreviewVO();
        vo.setCabinetId(cabinet.getId());
        vo.setCabinetName(cabinet.getName());
        List<OrderPreviewVO.Item> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int count = 0;
        for (int i = 0; i < req.getItems().size(); i++) {
            Product p = products.get(i);
            OrderCreateRequest.Item item = req.getItems().get(i);
            OrderPreviewVO.Item it = new OrderPreviewVO.Item();
            it.setProductId(p.getId());
            it.setName(p.getName());
            it.setImageUrl(p.getImageUrl());
            it.setPrice(p.getPrice());
            it.setQuantity(item.getQuantity());
            it.setAmount(p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())).setScale(2, RoundingMode.HALF_UP));
            Integer stock = stockService.redisStock(p.getId());
            it.setStock(stock == null ? p.getStock() : stock);
            it.setEnough(it.getStock() >= item.getQuantity());
            items.add(it);
            total = total.add(it.getAmount());
            count += item.getQuantity();
        }
        vo.setItems(items);
        vo.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        vo.setItemCount(count);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public BizOrder create(LoginUser user, OrderCreateRequest req) {
        Cabinet cabinet = resolveCabinet(req);
        List<Product> products = loadProducts(req, cabinet);
        OrderPreviewVO preview = preview(user, req);

        BizOrder order = new BizOrder();
        order.setOrderNo(nextOrderNo());
        order.setUserId(user.getId());
        order.setCabinetId(cabinet.getId());
        order.setDormId(cabinet.getDormId());
        order.setTotalAmount(preview.getTotalAmount());
        order.setItemCount(preview.getItemCount());
        order.setStatus("PENDING_PAYMENT");
        order.setExpireAt(LocalDateTime.now().plusMinutes(expireMinutes));
        order.setRemark(req.getRemark());
        order.setVersion(0);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        orderMapper.insert(order);

        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            OrderCreateRequest.Item reqItem = req.getItems().get(i);
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setOrderNo(order.getOrderNo());
            item.setProductId(p.getId());
            item.setProductName(p.getName());
            item.setProductImage(p.getImageUrl());
            item.setPrice(p.getPrice());
            item.setCostPrice(p.getCostPrice());
            item.setQuantity(reqItem.getQuantity());
            item.setAmount(p.getPrice().multiply(BigDecimal.valueOf(reqItem.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP));
            orderItemMapper.insert(item);
        }
        log.info("创建订单 {}，金额 {} 元（后端重算）", order.getOrderNo(), order.getTotalAmount());
        return order;
    }

    public OrderDetailVO detail(LoginUser user, String orderNo) {
        BizOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException(404, "订单不存在");
        }
        boolean admin = "ADMIN".equals(user.getRole());
        if (!admin && !order.getUserId().equals(user.getId())) {
            throw new BizException(403, "无权查看该订单");
        }
        return buildDetail(order);
    }

    public Page<BizOrder> myOrders(LoginUser user, int page, int size) {
        return orderMapper.selectPage(new Page<>(page, size), new LambdaQueryWrapper<BizOrder>()
                .eq(BizOrder::getUserId, user.getId())
                .orderByDesc(BizOrder::getId));
    }

    public Page<BizOrder> adminPage(int page, int size, String status, String keyword) {
        LambdaQueryWrapper<BizOrder> q = new LambdaQueryWrapper<BizOrder>()
                .eq(StringUtils.hasText(status), BizOrder::getStatus, status)
                .like(StringUtils.hasText(keyword), BizOrder::getOrderNo, keyword)
                .orderByDesc(BizOrder::getId);
        return orderMapper.selectPage(new Page<>(page, size), q);
    }

    public void cancel(LoginUser user, String orderNo) {
        BizOrder order = requireOrder(orderNo);
        if (!order.getUserId().equals(user.getId()) && !"ADMIN".equals(user.getRole())) {
            throw new BizException(403, "无权操作该订单");
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw new BizException("当前状态不可取消");
        }
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<BizOrder>()
                .eq(BizOrder::getId, order.getId())
                .eq(BizOrder::getStatus, "PENDING_PAYMENT")
                .set(BizOrder::getStatus, "CANCELLED")
                .set(BizOrder::getVersion, order.getVersion() + 1)
                .set(BizOrder::getUpdatedAt, LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException("订单状态已变更，请刷新后重试");
        }
    }

    public BizOrder confirmPickup(LoginUser user, String orderNo) {
        BizOrder order = requireOrder(orderNo);
        if (!order.getUserId().equals(user.getId())) {
            throw new BizException(403, "无权操作该订单");
        }
        if (!"PAID".equals(order.getStatus())) {
            throw new BizException("只有待取货订单可以确认取货");
        }
        LocalDateTime now = LocalDateTime.now();
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<BizOrder>()
                .eq(BizOrder::getId, order.getId())
                .eq(BizOrder::getStatus, "PAID")
                .set(BizOrder::getStatus, "COMPLETED")
                .set(BizOrder::getFinishTime, now)
                .set(BizOrder::getUpdatedAt, now)
                .set(BizOrder::getVersion, order.getVersion() + 1));
        if (rows == 0) {
            throw new BizException("订单状态已变更，请刷新后重试");
        }
        return orderMapper.selectById(order.getId());
    }

    public OrderDetailVO buildDetail(BizOrder order) {
        OrderDetailVO vo = new OrderDetailVO();
        vo.setOrder(order);
        vo.setItems(orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId())));
        vo.setPayment(paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getOrderId, order.getId()).orderByDesc(Payment::getId).last("LIMIT 1")));
        Cabinet cabinet = cabinetService.getById(order.getCabinetId());
        vo.setCabinetName(cabinet.getName());
        return vo;
    }

    public BizOrder requireOrder(String orderNo) {
        BizOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException(404, "订单不存在");
        }
        return order;
    }

    /**
     * 定时关闭超时未支付订单，释放占用的下单入口。
     */
    @Scheduled(fixedDelay = 60_000)
    public void closeExpiredOrders() {
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<BizOrder>()
                .eq(BizOrder::getStatus, "PENDING_PAYMENT")
                .lt(BizOrder::getExpireAt, LocalDateTime.now())
                .set(BizOrder::getStatus, "CLOSED")
                .set(BizOrder::getUpdatedAt, LocalDateTime.now()));
        if (rows > 0) {
            log.info("自动关闭超时未支付订单 {} 笔", rows);
        }
    }

    public List<Map<String, Object>> itemsOf(BizOrder order) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()))
                .stream().map(i -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("productId", i.getProductId());
                    m.put("name", i.getProductName());
                    m.put("quantity", i.getQuantity());
                    m.put("amount", i.getAmount());
                    return m;
                }).collect(Collectors.toList());
    }

    private Cabinet resolveCabinet(OrderCreateRequest req) {
        if (StringUtils.hasText(req.getCabinetToken())) {
            return cabinetService.getByToken(req.getCabinetToken());
        }
        Long productId = req.getItems().get(0).getProductId();
        Product p = productMapper.selectById(productId);
        if (p == null) {
            throw new BizException("商品不存在");
        }
        return cabinetService.getById(p.getCabinetId());
    }

    /**
     * 逐项校验商品归属、上下架状态与数量上限，并保持与请求相同的顺序。
     */
    private List<Product> loadProducts(OrderCreateRequest req, Cabinet cabinet) {
        List<Product> products = new ArrayList<>();
        for (OrderCreateRequest.Item item : req.getItems()) {
            if (item.getQuantity() == null || item.getQuantity() < 1 || item.getQuantity() > 20) {
                throw new BizException("单个商品数量需在 1-20 之间");
            }
            Product p = productMapper.selectById(item.getProductId());
            if (p == null) {
                throw new BizException("商品不存在：" + item.getProductId());
            }
            if (!p.getCabinetId().equals(cabinet.getId())) {
                throw new BizException("商品「" + p.getName() + "」不属于该柜机");
            }
            if (p.getStatus() == null || p.getStatus() != 1) {
                throw new BizException("商品「" + p.getName() + "」已下架");
            }
            products.add(p);
        }
        return products;
    }

    private String nextOrderNo() {
        return "SO" + LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + ThreadLocalRandom.current().nextInt(100, 999);
    }

    public Map<String, Object> pickupInfo(BizOrder order) {
        Map<String, Object> m = new HashMap<>();
        m.put("pickupCode", order.getPickupCode());
        m.put("status", order.getStatus());
        return m;
    }
}
