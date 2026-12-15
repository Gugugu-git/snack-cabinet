package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dorm.snack.common.BizException;
import com.dorm.snack.dto.DividendRuleRequest;
import com.dorm.snack.entity.DividendRule;
import com.dorm.snack.entity.Dorm;
import com.dorm.snack.entity.Settlement;
import com.dorm.snack.entity.SettlementItem;
import com.dorm.snack.mapper.BizOrderMapper;
import com.dorm.snack.mapper.DividendRuleMapper;
import com.dorm.snack.mapper.DormMapper;
import com.dorm.snack.mapper.DormMemberMapper;
import com.dorm.snack.mapper.SettlementItemMapper;
import com.dorm.snack.mapper.SettlementMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DividendService {

    private final SettlementMapper settlementMapper;
    private final SettlementItemMapper settlementItemMapper;
    private final DividendRuleMapper ruleMapper;
    private final DormMemberMapper dormMemberMapper;
    private final DormMapper dormMapper;
    private final BizOrderMapper orderMapper;

    public List<Map<String, Object>> list() {
        List<Settlement> settlements = settlementMapper.selectList(
                new LambdaQueryWrapper<Settlement>().orderByDesc(Settlement::getPeriod).orderByDesc(Settlement::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Settlement s : settlements) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("settlement", s);
            Dorm dorm = dormMapper.selectById(s.getDormId());
            m.put("dormName", dorm == null ? "" : dorm.getName());
            result.add(m);
        }
        return result;
    }

    public List<Map<String, Object>> members(Long dormId) {
        return dormMemberMapper.selectMembersWithUser(dormId);
    }

    public DividendRule ruleOf(Long dormId) {
        DividendRule rule = ruleMapper.selectOne(new LambdaQueryWrapper<DividendRule>()
                .eq(DividendRule::getDormId, dormId).eq(DividendRule::getStatus, 1)
                .orderByDesc(DividendRule::getId).last("LIMIT 1"));
        if (rule == null) {
            rule = new DividendRule();
            rule.setDormId(dormId);
            rule.setName("默认分红规则");
            rule.setPlatformFeeRate(new BigDecimal("0.10"));
            rule.setPeriodType("MONTHLY");
            rule.setStatus(1);
        }
        return rule;
    }

    @Transactional(rollbackFor = Exception.class)
    public DividendRule saveRule(DividendRuleRequest req) {
        DividendRule rule = ruleOf(req.getDormId());
        rule.setName(req.getName());
        rule.setPlatformFeeRate(req.getPlatformFeeRate());
        rule.setRemark(req.getRemark());
        rule.setStatus(1);
        if (rule.getId() == null) {
            rule.setPeriodType("MONTHLY");
            rule.setCreatedAt(LocalDateTime.now());
            ruleMapper.insert(rule);
        } else {
            ruleMapper.updateById(rule);
        }
        return rule;
    }

    /**
     * 生成周期结算单：销售额 - 成本 = 毛利，扣除平台服务费后按成员比例分配。
     */
    @Transactional(rollbackFor = Exception.class)
    public Settlement generate(Long dormId, String period, String operator) {
        Dorm dorm = dormMapper.selectById(dormId);
        if (dorm == null) {
            throw new BizException("宿舍不存在");
        }
        if (!StringUtils.hasText(period)) {
            period = LocalDate.now().minusMonths(1).toString().substring(0, 7);
        }
        if (!period.matches("\\d{4}-\\d{2}")) {
            throw new BizException("结算周期格式应为 yyyy-MM");
        }
        LocalDateTime start = LocalDate.parse(period + "-01").atStartOfDay();
        LocalDateTime end = start.plusMonths(1);

        Map<String, Object> summary = orderMapper.periodSummary(dormId, start, end);
        BigDecimal revenue = decimal(summary.get("revenue"));
        BigDecimal cost = decimal(summary.get("cost"));
        long orders = summary.get("orders") == null ? 0 : ((Number) summary.get("orders")).longValue();
        BigDecimal gross = revenue.subtract(cost).setScale(2, RoundingMode.HALF_UP);
        DividendRule rule = ruleOf(dormId);
        BigDecimal rate = rule.getPlatformFeeRate() == null ? BigDecimal.ZERO : rule.getPlatformFeeRate();
        BigDecimal fee = gross.compareTo(BigDecimal.ZERO) > 0
                ? gross.multiply(rate).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal distributable = gross.subtract(fee).setScale(2, RoundingMode.HALF_UP);

        List<Map<String, Object>> members = dormMemberMapper.selectMembersWithUser(dormId);
        if (members.isEmpty()) {
            throw new BizException("该宿舍暂无股东成员，无法分红");
        }

        Settlement settlement = settlementMapper.selectOne(new LambdaQueryWrapper<Settlement>()
                .eq(Settlement::getDormId, dormId).eq(Settlement::getPeriod, period));
        if (settlement != null && "CONFIRMED".equals(settlement.getStatus())) {
            throw new BizException("该周期结算单已确认，不能重复生成");
        }
        boolean create = settlement == null;
        if (create) {
            settlement = new Settlement();
            settlement.setSettlementNo("ST" + period.replace("-", "") + "-D" + dormId);
            settlement.setDormId(dormId);
            settlement.setPeriod(period);
            settlement.setCreatedBy(operator);
            settlement.setCreatedAt(LocalDateTime.now());
        }
        settlement.setRevenue(revenue);
        settlement.setCost(cost);
        settlement.setGrossProfit(gross);
        settlement.setPlatformFee(fee);
        settlement.setDistributable(distributable);
        settlement.setMemberCount(members.size());
        settlement.setOrderCount((int) orders);
        settlement.setStatus("DRAFT");
        settlement.setRemark("按 " + rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString()
                + "% 平台服务费计算，参与分红 " + members.size() + " 人");
        settlement.setUpdatedAt(LocalDateTime.now());
        if (create) {
            settlementMapper.insert(settlement);
        } else {
            settlementMapper.updateById(settlement);
            settlementItemMapper.delete(new LambdaQueryWrapper<SettlementItem>()
                    .eq(SettlementItem::getSettlementId, settlement.getId()));
        }

        BigDecimal totalRatio = BigDecimal.ZERO;
        for (Map<String, Object> m : members) {
            totalRatio = totalRatio.add(decimal(m.get("shareRatio")));
        }
        if (totalRatio.compareTo(BigDecimal.ZERO) == 0) {
            totalRatio = BigDecimal.ONE;
        }
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < members.size(); i++) {
            Map<String, Object> m = members.get(i);
            BigDecimal ratio = decimal(m.get("shareRatio"));
            BigDecimal weight = ratio.divide(totalRatio, 6, RoundingMode.HALF_UP);
            BigDecimal amount = i == members.size() - 1
                    ? distributable.subtract(allocated)
                    : distributable.multiply(weight).setScale(2, RoundingMode.HALF_UP);
            allocated = allocated.add(amount);
            SettlementItem item = new SettlementItem();
            item.setSettlementId(settlement.getId());
            item.setUserId(((Number) m.get("userId")).longValue());
            item.setNickname(String.valueOf(m.get("nickname")));
            item.setShareRatio(ratio);
            item.setAmount(amount);
            item.setRemark(amount.compareTo(BigDecimal.ZERO) < 0 ? "本期亏损，暂不分红" : "按持股比例分配");
            settlementItemMapper.insert(item);
        }
        return settlement;
    }

    public Settlement confirm(Long id, String operator) {
        Settlement settlement = settlementMapper.selectById(id);
        if (settlement == null) {
            throw new BizException(404, "结算单不存在");
        }
        if ("CONFIRMED".equals(settlement.getStatus())) {
            return settlement;
        }
        settlement.setStatus("CONFIRMED");
        settlement.setConfirmedAt(LocalDateTime.now());
        settlement.setUpdatedAt(LocalDateTime.now());
        settlementMapper.updateById(settlement);
        return settlement;
    }

    public Map<String, Object> detail(Long id) {
        Settlement settlement = settlementMapper.selectById(id);
        if (settlement == null) {
            throw new BizException(404, "结算单不存在");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("settlement", settlement);
        Dorm dorm = dormMapper.selectById(settlement.getDormId());
        m.put("dormName", dorm == null ? "" : dorm.getName());
        m.put("items", settlementItemMapper.selectList(new LambdaQueryWrapper<SettlementItem>()
                .eq(SettlementItem::getSettlementId, id).orderByDesc(SettlementItem::getAmount)));
        return m;
    }

    public List<Map<String, Object>> myDividends(Long userId) {
        return settlementItemMapper.selectByUser(userId);
    }

    /**
     * 分红规则修改后，重新计算 DRAFT 状态的结算单（这里只调整规则，重算由重新生成触发）。
     */
    public void refreshDraft(Long dormId) {
        settlementMapper.update(null, new LambdaUpdateWrapper<Settlement>()
                .eq(Settlement::getDormId, dormId).eq(Settlement::getStatus, "DRAFT")
                .set(Settlement::getStatus, "DRAFT"));
    }

    private BigDecimal decimal(Object v) {
        if (v == null) {
            return BigDecimal.ZERO;
        }
        if (v instanceof BigDecimal) {
            return (BigDecimal) v;
        }
        return new BigDecimal(v.toString());
    }
}
