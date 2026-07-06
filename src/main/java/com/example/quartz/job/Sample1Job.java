package com.example.quartz.job;

import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.scheduling.quartz.QuartzJobBean;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 示例 Job：可被 Quartz 调度执行的任务。
 *
 * 继承 QuartzJobBean（Spring 封装），重写 executeInternal。
 * 通过 JobDataMap 可接收创建任务时传入的参数。
 */
@Service
@DisallowConcurrentExecution
@Slf4j
public class Sample1Job implements Job {

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        JobDataMap dataMap = jobExecutionContext.getMergedJobDataMap();
        String name = dataMap.getString("name");
        log.info("我是测试任务1，今年刚满十八岁");
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        log.info("[Quartz Sample1Job] 任务执行, name={}, 时间={}", name, now);
    }
}