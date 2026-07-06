package com.example.quartz.service;

import com.example.quartz.entity.JobConfig;
import com.example.quartz.enums.JobEnum;
import com.example.quartz.mapper.JobConfigMapper;
import lombok.extern.slf4j.Slf4j;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 定时任务配置 Service：负责 t_job_config 的增删改查，
 * 并把配置同步到 Quartz Scheduler（注册 / 移除 / 更新任务）。
 */
@Slf4j
@Service
public class JobConfigService {

    private final JobConfigMapper jobConfigMapper;
    private final Scheduler scheduler;

    public JobConfigService(JobConfigMapper jobConfigMapper, Scheduler scheduler) {
        this.jobConfigMapper = jobConfigMapper;
        this.scheduler = scheduler;
    }

    /** 查询全部 */
    public List<JobConfig> listAll() {
        return jobConfigMapper.listAll();
    }

    /** 查询可用的 Job 枚举（页面下拉用） */
    public JobEnum[] listJobEnums() {
        return JobEnum.values();
    }

    /** 新增配置并立即注册到 Quartz */
    public void add(JobConfig config) {
        validateJobKey(config.getJobKey());
        jobConfigMapper.insert(config);
        if (config.getStatus() != null && config.getStatus() == 1) {
            scheduleJob(config);
        }
        log.info("新增任务配置: {}", config.getJobName());
    }

    /** 修改配置并同步到 Quartz（先删后建） */
    public void update(JobConfig config) {
        JobConfig old = jobConfigMapper.getById(config.getId());
        if (old == null) {
            throw new IllegalArgumentException("任务不存在: " + config.getId());
        }
        validateJobKey(config.getJobKey());
        // 先移除旧的 Quartz 任务
        unscheduleJob(old.getJobName(), old.getJobGroup());
        // 更新数据库
        jobConfigMapper.update(config);
        // 重新注册（若启用）
        if (config.getStatus() != null && config.getStatus() == 1) {
            scheduleJob(config);
        }
        log.info("修改任务配置: {}", config.getJobName());
    }

    /** 删除配置并从 Quartz 移除 */
    public void delete(Long id) {
        JobConfig config = jobConfigMapper.getById(id);
        if (config == null) {
            return;
        }
        unscheduleJob(config.getJobName(), config.getJobGroup());
        jobConfigMapper.deleteById(id);
        log.info("删除任务配置: {}", config.getJobName());
    }

    /** 启用 / 禁用任务 */
    public void toggleStatus(Long id) {
        JobConfig config = jobConfigMapper.getById(id);
        if (config == null) {
            throw new IllegalArgumentException("任务不存在: " + id);
        }
        int newStatus = config.getStatus() == 1 ? 0 : 1;
        config.setStatus(newStatus);
        jobConfigMapper.update(config);

        if (newStatus == 1) {
            scheduleJob(config);
        } else {
            unscheduleJob(config.getJobName(), config.getJobGroup());
        }
        log.info("切换任务状态: {} -> {}", config.getJobName(), newStatus == 1 ? "启用" : "禁用");
    }

    // ==================== Quartz 调度操作 ====================

    /**
     * 把一条配置注册到 Quartz（启动时和新增/启用时调用）
     */
    public void scheduleJob(JobConfig config) {
        try {
        // 创建任务键，用于唯一标识一个任务
            JobKey jobKey = jobKey(config);
        // 检查任务是否已存在，如果存在则跳过注册
            if (scheduler.checkExists(jobKey)) {
                log.warn("任务已存在，跳过注册: {}", jobKey);
                return;
            }

        // 根据任务键获取对应的任务枚举，如果不存在则跳过
            JobEnum jobEnum = JobEnum.of(config.getJobKey());
            if (jobEnum == null) {
                log.error("未知的 job_key: {}，跳过", config.getJobKey());
                return;
            }

        // 创建任务详情，设置任务名称、组名和参数
            JobDetail jobDetail = JobBuilder.newJob(jobEnum.getJobClass())
                    .withIdentity(config.getJobName(), config.getJobGroup())
                    .usingJobData("name", config.getParam() == null ? "" : config.getParam())
                    .storeDurably()
                    .build();

        // 创建触发器，设置 Cron 表达式
            Trigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity(config.getJobName() + "-trigger", config.getJobGroup())
                    .withSchedule(CronScheduleBuilder.cronSchedule(config.getCron()))
                    .build();

            // 将任务和触发器注册到调度器
            scheduler.scheduleJob(jobDetail, trigger);
            log.info("注册任务成功: {}, cron={}", config.getJobName(), config.getCron());
        } catch (SchedulerException e) {
        // 捕获并记录调度异常
            log.error("注册任务失败: " + config.getJobName(), e);
        }
    }

    /** 从 Quartz 移除任务 */
    public void unscheduleJob(String jobName, String jobGroup) {
        try {
            JobKey jobKey = JobKey.jobKey(jobName, jobGroup);
            if (scheduler.checkExists(jobKey)) {
                scheduler.deleteJob(jobKey);
                log.info("移除任务: {}", jobKey);
            }
        } catch (SchedulerException e) {
            log.error("移除任务失败: " + jobName, e);
        }
    }

    private JobKey jobKey(JobConfig config) {
        return JobKey.jobKey(config.getJobName(), config.getJobGroup());
    }

    private void validateJobKey(String jobKey) {
        if (JobEnum.of(jobKey) == null) {
            throw new IllegalArgumentException("非法的 job_key: " + jobKey + "，请在 JobEnum 中配置");
        }
    }
}