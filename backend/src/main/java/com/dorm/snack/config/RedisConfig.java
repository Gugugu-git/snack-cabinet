package com.dorm.snack.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

@Configuration
public class RedisConfig {

    /**
     * 库存扣减 Lua 脚本：单线程执行，保证「判断 + 扣减」的原子性，避免超卖。
     * KEYS[1] = 库存 key，ARGV[1] = 扣减数量
     * 返回 >=0 表示扣减成功并返回剩余库存；-2 库存不足；-1 key 不存在
     */
    @Bean("stockDeductScript")
    public DefaultRedisScript<Long> stockDeductScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(
                "local stock = redis.call('GET', KEYS[1])\n" +
                "if not stock then return -1 end\n" +
                "if tonumber(stock) < tonumber(ARGV[1]) then return -2 end\n" +
                "return redis.call('DECRBY', KEYS[1], ARGV[1])");
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 库存恢复脚本：用于支付成功但数据库乐观锁失败时的补偿。
     */
    @Bean("stockRestoreScript")
    public DefaultRedisScript<Long> stockRestoreScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText("return redis.call('INCRBY', KEYS[1], ARGV[1])");
        script.setResultType(Long.class);
        return script;
    }

    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory factory) {
        return new StringRedisTemplate(factory);
    }
}
