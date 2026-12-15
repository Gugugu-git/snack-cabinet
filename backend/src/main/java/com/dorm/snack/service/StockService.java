package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dorm.snack.common.BizException;
import com.dorm.snack.entity.Product;
import com.dorm.snack.entity.StockFlow;
import com.dorm.snack.mapper.ProductMapper;
import com.dorm.snack.mapper.StockFlowMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 库存核心：Redis + Lua 原子预扣，MySQL 条件更新兜底，流水留痕，低库存告警。
 */
@Slf4j
@Service
public class StockService {

    public static final String STOCK_KEY_PREFIX = "stock:product:";

    private final StringRedisTemplate redisTemplate;
    private final ProductMapper productMapper;
    private final StockFlowMapper stockFlowMapper;
    private final NotificationService notificationService;
    private final DefaultRedisScript<Long> deductScript;
    private final DefaultRedisScript<Long> restoreScript;

    public StockService(StringRedisTemplate redisTemplate,
                        ProductMapper productMapper,
                        StockFlowMapper stockFlowMapper,
                        NotificationService notificationService,
                        @Qualifier("stockDeductScript") DefaultRedisScript<Long> deductScript,
                        @Qualifier("stockRestoreScript") DefaultRedisScript<Long> restoreScript) {
        this.redisTemplate = redisTemplate;
        this.productMapper = productMapper;
        this.stockFlowMapper = stockFlowMapper;
        this.notificationService = notificationService;
        this.deductScript = deductScript;
        this.restoreScript = restoreScript;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initRedisStock() {
        List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>().eq(Product::getDeleted, 0));
        for (Product p : products) {
            redisTemplate.opsForValue().set(key(p.getId()), String.valueOf(p.getStock()));
        }
        log.info("已同步 {} 个商品库存到 Redis", products.size());
    }

    public String key(Long productId) {
        return STOCK_KEY_PREFIX + productId;
    }

    public Integer redisStock(Long productId) {
        String v = redisTemplate.opsForValue().get(key(productId));
        return v == null ? null : Integer.valueOf(v);
    }

    /**
     * Redis Lua 原子预扣：并发下不会出现负库存。
     */
    public boolean preDeduct(Long productId, int quantity) {
        Long r = redisTemplate.execute(deductScript, Collections.singletonList(key(productId)), String.valueOf(quantity));
        if (r != null && r == -1L) {
            Product p = productMapper.selectById(productId);
            if (p == null) {
                return false;
            }
            redisTemplate.opsForValue().set(key(productId), String.valueOf(p.getStock()));
            r = redisTemplate.execute(deductScript, Collections.singletonList(key(productId)), String.valueOf(quantity));
        }
        return r != null && r >= 0;
    }

    public void restoreRedis(Long productId, int quantity) {
        redisTemplate.execute(restoreScript, Collections.singletonList(key(productId)), String.valueOf(quantity));
    }

    public void syncRedis(Long productId, int stock) {
        redisTemplate.opsForValue().set(key(productId), String.valueOf(stock));
    }

    /**
     * 数据库条件更新扣减库存（乐观并发控制），并写入库存流水。必须在事务中调用。
     */
    @Transactional(rollbackFor = Exception.class)
    public void deductInDb(Product product, int quantity, String orderNo) {
        int rows = productMapper.deductStock(product.getId(), quantity);
        if (rows == 0) {
            throw new BizException(409, "商品「" + product.getName() + "」库存不足，请减少数量后重试");
        }
        Product after = productMapper.selectById(product.getId());
        writeFlow(product, after, -quantity, "SALE", orderNo, "system", "扫码购买");
        if (after.getStock() != null && after.getStock() <= after.getStockThreshold()) {
            alertIfLow(after);
        }
    }

    /**
     * 补货：数据库 + Redis 同步，写入 REPLENISH 流水。
     */
    @Transactional(rollbackFor = Exception.class)
    public Product replenish(Long productId, int quantity, String operator, String remark) {
        Product p = productMapper.selectById(productId);
        if (p == null) {
            throw new BizException("商品不存在");
        }
        productMapper.replenishStock(productId, quantity);
        Product after = productMapper.selectById(productId);
        writeFlow(p, after, quantity, "REPLENISH", null, operator, remark == null ? "补货" : remark);
        syncRedis(productId, after.getStock());
        return after;
    }

    /**
     * 库存盘点调整：直接把库存设置为目标值。
     */
    @Transactional(rollbackFor = Exception.class)
    public Product adjust(Long productId, int targetStock, String operator, String remark) {
        Product p = productMapper.selectById(productId);
        if (p == null) {
            throw new BizException("商品不存在");
        }
        int delta = targetStock - p.getStock();
        productMapper.replenishStock(productId, delta);
        Product after = productMapper.selectById(productId);
        writeFlow(p, after, delta, "ADJUST", null, operator, remark == null ? "盘点调整" : remark);
        syncRedis(productId, after.getStock());
        return after;
    }

    private void writeFlow(Product before, Product after, int delta, String type,
                           String orderNo, String operator, String remark) {
        StockFlow flow = new StockFlow();
        flow.setProductId(before.getId());
        flow.setCabinetId(before.getCabinetId());
        flow.setType(type);
        flow.setChangeQty(delta);
        flow.setBeforeStock(before.getStock());
        flow.setAfterStock(after.getStock());
        flow.setOrderNo(orderNo);
        flow.setOperator(operator == null ? "system" : operator);
        flow.setRemark(remark);
        flow.setCreatedAt(LocalDateTime.now());
        stockFlowMapper.insert(flow);
    }

    /**
     * 低库存告警：同一天同一商品只提醒一次，避免刷屏。
     */
    public void alertIfLow(Product p) {
        String dedupKey = "alert:low:" + p.getId() + ":" + LocalDate.now();
        Boolean first = redisTemplate.opsForValue().setIfAbsent(dedupKey, "1", Duration.ofHours(26));
        if (Boolean.FALSE.equals(first)) {
            return;
        }
        String title = "库存不足提醒：" + p.getName();
        String content = String.format("%s 当前库存 %d 件，低于阈值 %d 件，建议尽快补货。",
                p.getName(), p.getStock(), p.getStockThreshold());
        notificationService.toRole("ADMIN", "LOW_STOCK", title, content, "PRODUCT", p.getId());
        log.info("低库存告警已推送: {}", title);
    }
}
