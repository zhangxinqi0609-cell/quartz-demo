package com.example.quartz.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 自定义定时任务配置实体（对应 t_job_config 表）
 */
@Data
public class JobConfig {

    private Long id;

    /** 任务标识，对应 JobEnum.key */
    private String jobKey;

    /** 任务名称（描述） */
    private String jobName;

    /** 任务分组 */
    private String jobGroup;

    /** cron 表达式 */
    private String cron;

    /** 任务参数 */
    private String param;

    /** 状态：0=禁用，1=启用 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}