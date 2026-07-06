# quartz-demo

基于 **SpringBoot 2.7.2 + Quartz + MyBatis** 的定时任务 Demo，采用 **数据库驱动配置** 方案。

## 设计思路

任务配置完全由数据库表 `t_job_config` 驱动，代码里不硬编码任何 `JobDetail`/`Trigger`：

```
页面配置 ──> t_job_config 表 ──> QuartzApplicationRunner 启动加载 ──> Quartz Scheduler
                                       │
                                       └─ 通过 job_key 找到 JobEnum 对应的 Job 实现类
```

```
QuartzApplicationRunner具体实现逻辑：
	1、查询`t_job_config` 表里所有任务
	2、遍历查出的任务，如果状态是未启用则跳过
	3、状态已启用则scheduleJob里的逻辑
	4、scheduleJob具体逻辑为①通过jobName和group分组找到任务jobKey 		   		 
	//JobKey jobkey = JobKey.jobKey(config.getJobName(), config.getJobGroup());
	5、检查是否已经注册
	6、根据任务名判断是否是合法的任务
	7、创建任务详情
            JobDetail jobDetail = JobBuilder.newJob(jobEnum.getJobClass())
                    .withIdentity(config.getJobName(), config.getJobGroup())
                    .usingJobData("name", config.getParam() == null ? "" : 			 	                     config.getParam())  
                    .storeDurably()
                    .build();
     8、创建触发器，设置 Cron 表达式
     9、将任务和触发器注册到调度器
```

- **官方 QRTZ\_ 表**：Quartz 内部持久化（Trigger/JobDetail 运行状态）
- **自定义 t_job_config 表**：业务配置（哪个 Job、cron、参数、是否启用）

## 核心概念

| 概念        | 说明                                                |
| ----------- | --------------------------------------------------- |
| `Job`       | 任务接口，定义“做什么”（业务逻辑）                  |
| `JobDetail` | 任务详情，绑定 Job 实现类 + 参数（JobDataMap）      |
| `Trigger`   | 触发器，定义“何时做”（SimpleTrigger / CronTrigger） |
| `Scheduler` | 调度器，把 JobDetail 和 Trigger 组合起来调度执行    |
| `JobEnum`   | 枚举，列出代码里所有可被配置的 Job（避免硬编码）    |

## 项目结构

```
src/main/java/com/example/quartz
├── QuartzDemoApplication.java        启动类（@MapperScan）
├── config
│   └── QuartzApplicationRunner.java  启动加载器：读表注册任务
├── enums
│   └── JobEnum.java                  Job 枚举（新增 Job 在这里加一项）
├── entity
│   └── JobConfig.java                t_job_config 实体
├── mapper
│   └── JobConfigMapper.java          MyBatis Mapper（注解方式）
├── service
│   └── JobConfigService.java         增删改查 + 同步到 Quartz
├── job
│   ├── SampleJob.java                示例任务（继承 QuartzJobBean）
│   └── Sample1Job.java               示例任务1（实现 Job 接口）
└── controller
    └── JobConfigController.java      页面配置接口
```

## 准备数据库

1. 建库 `quartz_demo`
2. 执行 Quartz 官方 SQL（`tables_mysql_innodb.sql`，位于 quartz jar 包内 `org/quartz/impl/jdbcjobstore/`）
3. 执行本项目自定义表 SQL：`sql/t_job_config.sql`（含示例数据）

```sql
#
# In your Quartz properties file, you'll need to set
# org.quartz.jobStore.driverDelegateClass = org.quartz.impl.jdbcjobstore.StdJDBCDelegate
#
#
# By: Ron Cordell - roncordell
#  I didn't see this anywhere, so I thought I'd post it here. This is the script from Quartz to create the tables in a MySQL database, modified to use INNODB instead of MYISAM.

DROP TABLE IF EXISTS QRTZ_FIRED_TRIGGERS;
DROP TABLE IF EXISTS QRTZ_PAUSED_TRIGGER_GRPS;
DROP TABLE IF EXISTS QRTZ_SCHEDULER_STATE;
DROP TABLE IF EXISTS QRTZ_LOCKS;
DROP TABLE IF EXISTS QRTZ_SIMPLE_TRIGGERS;
DROP TABLE IF EXISTS QRTZ_SIMPROP_TRIGGERS;
DROP TABLE IF EXISTS QRTZ_CRON_TRIGGERS;
DROP TABLE IF EXISTS QRTZ_BLOB_TRIGGERS;
DROP TABLE IF EXISTS QRTZ_TRIGGERS;
DROP TABLE IF EXISTS QRTZ_JOB_DETAILS;
DROP TABLE IF EXISTS QRTZ_CALENDARS;

CREATE TABLE QRTZ_JOB_DETAILS(
SCHED_NAME VARCHAR(120) NOT NULL,
JOB_NAME VARCHAR(190) NOT NULL,
JOB_GROUP VARCHAR(190) NOT NULL,
DESCRIPTION VARCHAR(250) NULL,
JOB_CLASS_NAME VARCHAR(250) NOT NULL,
IS_DURABLE VARCHAR(1) NOT NULL,
IS_NONCONCURRENT VARCHAR(1) NOT NULL,
IS_UPDATE_DATA VARCHAR(1) NOT NULL,
REQUESTS_RECOVERY VARCHAR(1) NOT NULL,
JOB_DATA BLOB NULL,
PRIMARY KEY (SCHED_NAME,JOB_NAME,JOB_GROUP))
ENGINE=InnoDB;

CREATE TABLE QRTZ_TRIGGERS (
SCHED_NAME VARCHAR(120) NOT NULL,
TRIGGER_NAME VARCHAR(190) NOT NULL,
TRIGGER_GROUP VARCHAR(190) NOT NULL,
JOB_NAME VARCHAR(190) NOT NULL,
JOB_GROUP VARCHAR(190) NOT NULL,
DESCRIPTION VARCHAR(250) NULL,
NEXT_FIRE_TIME BIGINT(13) NULL,
PREV_FIRE_TIME BIGINT(13) NULL,
PRIORITY INTEGER NULL,
TRIGGER_STATE VARCHAR(16) NOT NULL,
TRIGGER_TYPE VARCHAR(8) NOT NULL,
START_TIME BIGINT(13) NOT NULL,
END_TIME BIGINT(13) NULL,
CALENDAR_NAME VARCHAR(190) NULL,
MISFIRE_INSTR SMALLINT(2) NULL,
JOB_DATA BLOB NULL,
PRIMARY KEY (SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP),
FOREIGN KEY (SCHED_NAME,JOB_NAME,JOB_GROUP)
REFERENCES QRTZ_JOB_DETAILS(SCHED_NAME,JOB_NAME,JOB_GROUP))
ENGINE=InnoDB;

CREATE TABLE QRTZ_SIMPLE_TRIGGERS (
SCHED_NAME VARCHAR(120) NOT NULL,
TRIGGER_NAME VARCHAR(190) NOT NULL,
TRIGGER_GROUP VARCHAR(190) NOT NULL,
REPEAT_COUNT BIGINT(7) NOT NULL,
REPEAT_INTERVAL BIGINT(12) NOT NULL,
TIMES_TRIGGERED BIGINT(10) NOT NULL,
PRIMARY KEY (SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP),
FOREIGN KEY (SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP)
REFERENCES QRTZ_TRIGGERS(SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP))
ENGINE=InnoDB;

CREATE TABLE QRTZ_CRON_TRIGGERS (
SCHED_NAME VARCHAR(120) NOT NULL,
TRIGGER_NAME VARCHAR(190) NOT NULL,
TRIGGER_GROUP VARCHAR(190) NOT NULL,
CRON_EXPRESSION VARCHAR(120) NOT NULL,
TIME_ZONE_ID VARCHAR(80),
PRIMARY KEY (SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP),
FOREIGN KEY (SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP)
REFERENCES QRTZ_TRIGGERS(SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP))
ENGINE=InnoDB;

CREATE TABLE QRTZ_SIMPROP_TRIGGERS
  (
    SCHED_NAME VARCHAR(120) NOT NULL,
    TRIGGER_NAME VARCHAR(190) NOT NULL,
    TRIGGER_GROUP VARCHAR(190) NOT NULL,
    STR_PROP_1 VARCHAR(512) NULL,
    STR_PROP_2 VARCHAR(512) NULL,
    STR_PROP_3 VARCHAR(512) NULL,
    INT_PROP_1 INT NULL,
    INT_PROP_2 INT NULL,
    LONG_PROP_1 BIGINT NULL,
    LONG_PROP_2 BIGINT NULL,
    DEC_PROP_1 NUMERIC(13,4) NULL,
    DEC_PROP_2 NUMERIC(13,4) NULL,
    BOOL_PROP_1 VARCHAR(1) NULL,
    BOOL_PROP_2 VARCHAR(1) NULL,
    PRIMARY KEY (SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP),
    FOREIGN KEY (SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP)
    REFERENCES QRTZ_TRIGGERS(SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP))
ENGINE=InnoDB;

CREATE TABLE QRTZ_BLOB_TRIGGERS (
SCHED_NAME VARCHAR(120) NOT NULL,
TRIGGER_NAME VARCHAR(190) NOT NULL,
TRIGGER_GROUP VARCHAR(190) NOT NULL,
BLOB_DATA BLOB NULL,
PRIMARY KEY (SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP),
INDEX (SCHED_NAME,TRIGGER_NAME, TRIGGER_GROUP),
FOREIGN KEY (SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP)
REFERENCES QRTZ_TRIGGERS(SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP))
ENGINE=InnoDB;

CREATE TABLE QRTZ_CALENDARS (
SCHED_NAME VARCHAR(120) NOT NULL,
CALENDAR_NAME VARCHAR(190) NOT NULL,
CALENDAR BLOB NOT NULL,
PRIMARY KEY (SCHED_NAME,CALENDAR_NAME))
ENGINE=InnoDB;

CREATE TABLE QRTZ_PAUSED_TRIGGER_GRPS (
SCHED_NAME VARCHAR(120) NOT NULL,
TRIGGER_GROUP VARCHAR(190) NOT NULL,
PRIMARY KEY (SCHED_NAME,TRIGGER_GROUP))
ENGINE=InnoDB;

CREATE TABLE QRTZ_FIRED_TRIGGERS (
SCHED_NAME VARCHAR(120) NOT NULL,
ENTRY_ID VARCHAR(95) NOT NULL,
TRIGGER_NAME VARCHAR(190) NOT NULL,
TRIGGER_GROUP VARCHAR(190) NOT NULL,
INSTANCE_NAME VARCHAR(190) NOT NULL,
FIRED_TIME BIGINT(13) NOT NULL,
SCHED_TIME BIGINT(13) NOT NULL,
PRIORITY INTEGER NOT NULL,
STATE VARCHAR(16) NOT NULL,
JOB_NAME VARCHAR(190) NULL,
JOB_GROUP VARCHAR(190) NULL,
IS_NONCONCURRENT VARCHAR(1) NULL,
REQUESTS_RECOVERY VARCHAR(1) NULL,
PRIMARY KEY (SCHED_NAME,ENTRY_ID))
ENGINE=InnoDB;

CREATE TABLE QRTZ_SCHEDULER_STATE (
SCHED_NAME VARCHAR(120) NOT NULL,
INSTANCE_NAME VARCHAR(190) NOT NULL,
LAST_CHECKIN_TIME BIGINT(13) NOT NULL,
CHECKIN_INTERVAL BIGINT(13) NOT NULL,
PRIMARY KEY (SCHED_NAME,INSTANCE_NAME))
ENGINE=InnoDB;

CREATE TABLE QRTZ_LOCKS (
SCHED_NAME VARCHAR(120) NOT NULL,
LOCK_NAME VARCHAR(40) NOT NULL,
PRIMARY KEY (SCHED_NAME,LOCK_NAME))
ENGINE=InnoDB;

CREATE INDEX IDX_QRTZ_J_REQ_RECOVERY ON QRTZ_JOB_DETAILS(SCHED_NAME,REQUESTS_RECOVERY);
CREATE INDEX IDX_QRTZ_J_GRP ON QRTZ_JOB_DETAILS(SCHED_NAME,JOB_GROUP);

CREATE INDEX IDX_QRTZ_T_J ON QRTZ_TRIGGERS(SCHED_NAME,JOB_NAME,JOB_GROUP);
CREATE INDEX IDX_QRTZ_T_JG ON QRTZ_TRIGGERS(SCHED_NAME,JOB_GROUP);
CREATE INDEX IDX_QRTZ_T_C ON QRTZ_TRIGGERS(SCHED_NAME,CALENDAR_NAME);
CREATE INDEX IDX_QRTZ_T_G ON QRTZ_TRIGGERS(SCHED_NAME,TRIGGER_GROUP);
CREATE INDEX IDX_QRTZ_T_STATE ON QRTZ_TRIGGERS(SCHED_NAME,TRIGGER_STATE);
CREATE INDEX IDX_QRTZ_T_N_STATE ON QRTZ_TRIGGERS(SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP,TRIGGER_STATE);
CREATE INDEX IDX_QRTZ_T_N_G_STATE ON QRTZ_TRIGGERS(SCHED_NAME,TRIGGER_GROUP,TRIGGER_STATE);
CREATE INDEX IDX_QRTZ_T_NEXT_FIRE_TIME ON QRTZ_TRIGGERS(SCHED_NAME,NEXT_FIRE_TIME);
CREATE INDEX IDX_QRTZ_T_NFT_ST ON QRTZ_TRIGGERS(SCHED_NAME,TRIGGER_STATE,NEXT_FIRE_TIME);
CREATE INDEX IDX_QRTZ_T_NFT_MISFIRE ON QRTZ_TRIGGERS(SCHED_NAME,MISFIRE_INSTR,NEXT_FIRE_TIME);
CREATE INDEX IDX_QRTZ_T_NFT_ST_MISFIRE ON QRTZ_TRIGGERS(SCHED_NAME,MISFIRE_INSTR,NEXT_FIRE_TIME,TRIGGER_STATE);
CREATE INDEX IDX_QRTZ_T_NFT_ST_MISFIRE_GRP ON QRTZ_TRIGGERS(SCHED_NAME,MISFIRE_INSTR,NEXT_FIRE_TIME,TRIGGER_GROUP,TRIGGER_STATE);

CREATE INDEX IDX_QRTZ_FT_TRIG_INST_NAME ON QRTZ_FIRED_TRIGGERS(SCHED_NAME,INSTANCE_NAME);
CREATE INDEX IDX_QRTZ_FT_INST_JOB_REQ_RCVRY ON QRTZ_FIRED_TRIGGERS(SCHED_NAME,INSTANCE_NAME,REQUESTS_RECOVERY);
CREATE INDEX IDX_QRTZ_FT_J_G ON QRTZ_FIRED_TRIGGERS(SCHED_NAME,JOB_NAME,JOB_GROUP);
CREATE INDEX IDX_QRTZ_FT_JG ON QRTZ_FIRED_TRIGGERS(SCHED_NAME,JOB_GROUP);
CREATE INDEX IDX_QRTZ_FT_T_G ON QRTZ_FIRED_TRIGGERS(SCHED_NAME,TRIGGER_NAME,TRIGGER_GROUP);
CREATE INDEX IDX_QRTZ_FT_TG ON QRTZ_FIRED_TRIGGERS(SCHED_NAME,TRIGGER_GROUP);

commit;
```

自定义表:t_job_config

```sql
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
```



## 运行

```bash
mvn spring-boot:run
```

启动后控制台会输出：

```
====== 开始加载定时任务配置 ======
注册任务成功: 示例任务, cron=0/10 * * * * ?
====== 定时任务加载完成，共 1 个，启用 1 个 ======
```

随后每 10 秒打印一次 `[Quartz SampleJob] 任务执行`。

## 页面配置接口

```bash
# 查询所有配置
curl http://localhost:8081/jobConfig

# 查询可选的 Job 枚举（页面下拉用）
curl http://localhost:8081/jobConfig/enums

# 新增任务配置（jobKey 必须是 JobEnum 中已定义的值）
curl -X POST http://localhost:8081/jobConfig \
  -H "Content-Type: application/json" \
  -d '{"jobKey":"SAMPLE_JOB","jobName":"测试任务","jobGroup":"demo-group","cron":"0/30 * * * * ?","param":"hello","status":1}'

# 修改任务配置
curl -X PUT http://localhost:8081/jobConfig \
  -H "Content-Type: application/json" \
  -d '{"id":1,"jobKey":"SAMPLE_JOB","jobName":"示例任务","jobGroup":"demo-group","cron":"0/20 * * * * ?","param":"改了","status":1}'

# 启用 / 禁用
curl -X PUT http://localhost:8081/jobConfig/toggle/1

# 删除
curl -X DELETE http://localhost:8081/jobConfig/1
```

## 新增一个定时任务的步骤

1. 编写 Job 类（继承 `QuartzJobBean` 或实现 `Job`），例如 `DataSyncJob`
2. 在 `JobEnum` 中追加一项：`DATA_SYNC_JOB("DATA_SYNC_JOB", "数据同步", DataSyncJob.class)`
3. 通过页面/接口在 `t_job_config` 表新增配置，`job_key` 填 `DATA_SYNC_JOB`
4. 启动项目或调用接口，任务即生效

> 这样业务代码里**完全不硬编码**任务调度，新增 Job 只需加枚举 + 数据库配置。









