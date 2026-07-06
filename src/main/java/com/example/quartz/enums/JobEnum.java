package com.example.quartz.enums;

import com.example.quartz.job.Sample1Job;
import com.example.quartz.job.SampleJob;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.quartz.Job;

import java.util.Arrays;

/**
 * 定时任务枚举：列出代码里所有“可被页面配置”的 Job。
 *
 * 设计目的：避免在业务代码里硬编码 Job 类。
 * - 新增一个 Job 类后，只需在这里加一个枚举项；
 * - 页面通过 {@link #getKey()} 选择要配置的任务；
 * - 启动时 QuartzApplicationRunner 根据 job_key 反查到对应的 Job 实现类。
 */
@Getter
@AllArgsConstructor
public enum JobEnum {

    /** 示例任务（继承 QuartzJobBean） */
    SAMPLE_JOB("SAMPLE_JOB", "示例任务", SampleJob.class),

    /** 示例任务1（直接实现 Job 接口，禁止并发执行） */
    SAMPLE1_JOB("SAMPLE1_JOB", "示例任务1", Sample1Job.class),

    // 新增 Job 时在这里追加一项即可，例如：
    // DATA_SYNC_JOB("DATA_SYNC_JOB", "数据同步任务", DataSyncJob.class),
    ;

    /** 任务标识（页面配置时填的 job_key，需与之一致） */
    private final String key;

    /** 任务描述（页面展示用） */
    private final String desc;

    /** 对应的 Quartz Job 实现类 */
    private final Class<? extends Job> jobClass;

    /**
     * 根据 key 获取枚举项，找不到返回 null
     */
    public static JobEnum of(String key) {
        return Arrays.stream(values())
                .filter(e -> e.key.equals(key))
                .findFirst()
                .orElse(null);
    }
}