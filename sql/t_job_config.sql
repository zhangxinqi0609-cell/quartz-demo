-- 自定义定时任务配置表（区别于 Quartz 官方的 QRTZ_* 表）
-- 作用：存放“页面配置的任务”，项目启动时由 QuartzApplicationRunner 读取并注册到 Quartz
-- 官方表负责 Quartz 内部持久化（Trigger/JobDetail 状态），本表只负责“业务配置”
DROP TABLE IF EXISTS `t_job_config`;
CREATE TABLE `t_job_config` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `job_key`        VARCHAR(64)  NOT NULL COMMENT '任务标识，对应 JobEnum 的 key（决定执行哪个 Job 类）',
  `job_name`       VARCHAR(128) NOT NULL COMMENT '任务名称（描述）',
  `job_group`      VARCHAR(64)  NOT NULL DEFAULT 'demo-group' COMMENT '任务分组',
  `cron`           VARCHAR(128) NOT NULL COMMENT 'cron 表达式',
  `param`          VARCHAR(512)          DEFAULT NULL COMMENT '任务参数（透传给 JobDataMap）',
  `status`         TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0=禁用，1=启用',
  `create_time`    DATETIME              DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME              DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_job_group_name` (`job_group`, `job_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自定义定时任务配置表';

-- 示例数据：配置一个每 10 秒执行的 SampleJob
INSERT INTO `t_job_config` (`job_key`, `job_name`, `job_group`, `cron`, `param`, `status`)
VALUES
    ('SAMPLE_JOB', '简单任务', 'demo-group', '0/10 * * * * ?', '静态任务', 1),
    ('SAMPLE1_JOB', '任务示例', 'demo-group', '0/10 * * * * ?', '静态任务', 1)
       ;