package com.example.quartz.controller;

import com.example.quartz.entity.JobConfig;
import com.example.quartz.enums.JobEnum;
import com.example.quartz.service.JobConfigService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时任务配置接口（页面用）：
 *   - 查询所有配置
 *   - 查询可选的 Job 枚举（页面下拉）
 *   - 新增 / 修改 / 删除
 *   - 启用 / 禁用
 *
 * 注意：jobKey 必须是 JobEnum 中已定义的值，否则新增/修改会报错。
 */
@RestController
@RequestMapping("/jobConfig")
public class JobConfigController {

    private final JobConfigService jobConfigService;

    public JobConfigController(JobConfigService jobConfigService) {
        this.jobConfigService = jobConfigService;
    }

    /** 查询所有任务配置 */
    @GetMapping
    public List<JobConfig> list() {
        return jobConfigService.listAll();
    }

    /** 查询可选的 Job 枚举（页面下拉用） */
    @GetMapping("/enums")
    public JobEnum[] enums() {
        return jobConfigService.listJobEnums();
    }

    /** 新增任务配置 */
    @PostMapping
    public Map<String, Object> add(@RequestBody JobConfig config) {
        jobConfigService.add(config);
        return ok("新增成功");
    }

    /** 修改任务配置 */
    @PutMapping
    public Map<String, Object> update(@RequestBody JobConfig config) {
        jobConfigService.update(config);
        return ok("修改成功");
    }

    /** 删除任务配置 */
    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        jobConfigService.delete(id);
        return ok("删除成功");
    }

    /** 启用 / 禁用 */
    @PutMapping("/toggle/{id}")
    public Map<String, Object> toggle(@PathVariable Long id) {
        jobConfigService.toggleStatus(id);
        return ok("状态已切换");
    }

    private Map<String, Object> ok(String msg) {
        Map<String, Object> map = new HashMap<>();
        map.put("success", true);
        map.put("msg", msg);
        return map;
    }
}