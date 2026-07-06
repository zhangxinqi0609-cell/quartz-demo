package com.example.quartz.config;

import com.example.quartz.entity.JobConfig;
import com.example.quartz.service.JobConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 项目启动后执行：从 t_job_config 表加载所有启用的任务配置，
 * 逐一注册到 Quartz Scheduler。
 *
 * 这样任务配置完全由数据库驱动，代码里不硬编码任何 JobDetail/Trigger。
 */
@Slf4j
@Order(1)
@Component
public class QuartzApplicationRunner implements ApplicationRunner {

    private final JobConfigService jobConfigService;

    public QuartzApplicationRunner(JobConfigService jobConfigService) {
        this.jobConfigService = jobConfigService;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("====== 开始加载定时任务配置 ======");
        List<JobConfig> jobs = jobConfigService.listAll();
        if (jobs.isEmpty()) {
            log.info("未配置任何定时任务");
            return;
        }

        int success = 0;
        for (JobConfig job : jobs) {
            if (job.getStatus() != null && job.getStatus() == 1) {
                jobConfigService.scheduleJob(job);
                success++;
            } else {
                log.info("任务已禁用，跳过: {}", job.getJobName());
            }
        }
        log.info("====== 定时任务加载完成，共 {} 个，启用 {} 个 ======", jobs.size(), success);
    }
}