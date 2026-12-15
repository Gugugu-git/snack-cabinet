package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dorm.snack.common.BizException;
import com.dorm.snack.dto.ProductRequest;
import com.dorm.snack.entity.Cabinet;
import com.dorm.snack.entity.Product;
import com.dorm.snack.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;
    private final CabinetService cabinetService;
    private final StockService stockService;

    public List<Product> listByCabinet(Long cabinetId, boolean onlyOnShelf) {
        LambdaQueryWrapper<Product> q = new LambdaQueryWrapper<Product>()
                .eq(Product::getCabinetId, cabinetId)
                .orderByAsc(Product::getId);
        if (onlyOnShelf) {
            q.eq(Product::getStatus, 1);
        }
        List<Product> list = productMapper.selectList(q);
        for (Product p : list) {
            Integer redisStock = stockService.redisStock(p.getId());
            if (redisStock != null) {
                p.setStock(redisStock);
            }
        }
        return list;
    }

    public Page<Product> page(int page, int size, Long cabinetId, String keyword, Integer status) {
        LambdaQueryWrapper<Product> q = new LambdaQueryWrapper<Product>()
                .eq(cabinetId != null, Product::getCabinetId, cabinetId)
                .like(StringUtils.hasText(keyword), Product::getName, keyword)
                .eq(status != null, Product::getStatus, status)
                .orderByAsc(Product::getId);
        return productMapper.selectPage(new Page<>(page, size), q);
    }

    public Product get(Long id) {
        Product p = productMapper.selectById(id);
        if (p == null) {
            throw new BizException(404, "商品不存在");
        }
        return p;
    }

    @Transactional(rollbackFor = Exception.class)
    public Product create(ProductRequest req) {
        Cabinet cabinet = cabinetService.getById(req.getCabinetId());
        Product p = new Product();
        copy(req, p);
        p.setId(null);
        p.setSalesCount(0);
        p.setVersion(0);
        p.setDeleted(0);
        p.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        p.setCabinetId(cabinet.getId());
        productMapper.insert(p);
        stockService.syncRedis(p.getId(), p.getStock());
        return p;
    }

    @Transactional(rollbackFor = Exception.class)
    public Product update(ProductRequest req) {
        if (req.getId() == null) {
            throw new BizException("商品ID不能为空");
        }
        Product p = get(req.getId());
        copy(req, p);
        productMapper.updateById(p);
        stockService.syncRedis(p.getId(), p.getStock());
        return p;
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer status) {
        Product p = get(id);
        p.setStatus(status);
        productMapper.updateById(p);
        if (status != null && status == 1 && p.getStock() <= p.getStockThreshold()) {
            stockService.alertIfLow(p);
        }
    }

    public List<Product> lowStock() {
        List<Product> list = productMapper.selectLowStock();
        for (Product p : list) {
            Integer redisStock = stockService.redisStock(p.getId());
            if (redisStock != null) {
                p.setStock(redisStock);
            }
        }
        return list;
    }

    public Product replenish(Long id, int quantity, String operator, String remark) {
        return stockService.replenish(id, quantity, operator, remark);
    }

    public Product adjust(Long id, int targetStock, String operator, String remark) {
        return stockService.adjust(id, targetStock, operator, remark);
    }

    private void copy(ProductRequest req, Product p) {
        p.setName(req.getName());
        p.setCategory(req.getCategory() == null ? "零食" : req.getCategory());
        p.setPrice(req.getPrice().setScale(2, java.math.RoundingMode.HALF_UP));
        p.setCostPrice(req.getCostPrice() == null ? BigDecimal.ZERO : req.getCostPrice().setScale(2, java.math.RoundingMode.HALF_UP));
        p.setStock(req.getStock());
        p.setStockThreshold(req.getStockThreshold() == null ? 5 : req.getStockThreshold());
        p.setImageUrl(req.getImageUrl());
        p.setDescription(req.getDescription());
        p.setCabinetId(req.getCabinetId());
        if (req.getStatus() != null) {
            p.setStatus(req.getStatus());
        }
    }
}
