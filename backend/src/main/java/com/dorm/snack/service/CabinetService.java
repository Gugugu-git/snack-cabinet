package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dorm.snack.common.BizException;
import com.dorm.snack.entity.Cabinet;
import com.dorm.snack.entity.Dorm;
import com.dorm.snack.entity.Product;
import com.dorm.snack.mapper.CabinetMapper;
import com.dorm.snack.mapper.DormMapper;
import com.dorm.snack.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CabinetService {

    private final CabinetMapper cabinetMapper;
    private final DormMapper dormMapper;
    private final ProductMapper productMapper;

    public List<Cabinet> listAll() {
        List<Cabinet> cabinets = cabinetMapper.selectList(new LambdaQueryWrapper<Cabinet>().orderByAsc(Cabinet::getId));
        Map<Long, Dorm> dormMap = dormMapper.selectList(null).stream()
                .collect(Collectors.toMap(Dorm::getId, Function.identity()));
        for (Cabinet c : cabinets) {
            Dorm dorm = dormMap.get(c.getDormId());
            c.setDormName(dorm == null ? null : dorm.getName());
            c.setProductCount(Math.toIntExact(productMapper.selectCount(
                    new LambdaQueryWrapper<Product>().eq(Product::getCabinetId, c.getId()))));
        }
        return cabinets;
    }

    public Cabinet getByToken(String token) {
        Cabinet cabinet = cabinetMapper.selectOne(new LambdaQueryWrapper<Cabinet>().eq(Cabinet::getQrToken, token));
        if (cabinet == null) {
            throw new BizException(404, "二维码无效，未找到对应柜机");
        }
        if (cabinet.getStatus() == null || cabinet.getStatus() != 1) {
            throw new BizException(403, "该柜机已停用");
        }
        Dorm dorm = dormMapper.selectById(cabinet.getDormId());
        cabinet.setDormName(dorm == null ? null : dorm.getName());
        return cabinet;
    }

    public Cabinet getById(Long id) {
        Cabinet cabinet = cabinetMapper.selectById(id);
        if (cabinet == null) {
            throw new BizException(404, "柜机不存在");
        }
        return cabinet;
    }

    public Cabinet create(Cabinet cabinet) {
        Long exists = cabinetMapper.selectCount(new LambdaQueryWrapper<Cabinet>()
                .eq(Cabinet::getCabinetNo, cabinet.getCabinetNo()));
        if (exists != null && exists > 0) {
            throw new BizException("柜机编号已存在");
        }
        if (cabinet.getDormId() == null || dormMapper.selectById(cabinet.getDormId()) == null) {
            throw new BizException("所属宿舍不存在");
        }
        cabinet.setId(null);
        cabinet.setQrToken("qrc_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        cabinet.setStatus(cabinet.getStatus() == null ? 1 : cabinet.getStatus());
        cabinetMapper.insert(cabinet);
        return cabinet;
    }

    public Cabinet update(Cabinet cabinet) {
        Cabinet db = getById(cabinet.getId());
        db.setName(cabinet.getName());
        db.setLocation(cabinet.getLocation());
        db.setStatus(cabinet.getStatus());
        cabinetMapper.updateById(db);
        return db;
    }

    public Cabinet resetToken(Long id) {
        Cabinet cabinet = getById(id);
        cabinet.setQrToken("qrc_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        cabinetMapper.updateById(cabinet);
        return cabinet;
    }
}
