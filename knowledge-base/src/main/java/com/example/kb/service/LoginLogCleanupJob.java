package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.entity.LoginLog;
import com.example.kb.mapper.LoginLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 登录日志清理：每天凌晨3点清理30天前的记录
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LoginLogCleanupJob {

    private final LoginLogMapper loginLogMapper;

    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanup() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(30);
        try {
            loginLogMapper.delete(new LambdaQueryWrapper<LoginLog>().lt(LoginLog::getCreateTime, threshold));
        } catch (Exception e) {
            log.warn("清理登录日志失败: {}", e.getMessage());
        }
    }
}
