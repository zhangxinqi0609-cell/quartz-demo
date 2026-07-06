package com.example.quartz.mapper;

import com.example.quartz.entity.JobConfig;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * t_job_config 表的 MyBatis Mapper（注解方式）。
 *
 * 配合 application.yml 的 map-underscore-to-camel-case=true，
 * 数据库下划线字段自动映射到驼峰属性（job_key -> jobKey）。
 */
@Mapper
public interface JobConfigMapper {

    /** 查询所有任务配置 */
    @Select("SELECT id, job_key, job_name, job_group, cron, param, status, create_time, update_time "
            + "FROM t_job_config ORDER BY id")
    List<JobConfig> listAll();

    /** 根据 id 查询 */
    @Select("SELECT id, job_key, job_name, job_group, cron, param, status, create_time, update_time "
            + "FROM t_job_config WHERE id = #{id}")
    JobConfig getById(Long id);

    /** 查询所有启用的任务（启动时加载用） */
    @Select("SELECT id, job_key, job_name, job_group, cron, param, status, create_time, update_time "
            + "FROM t_job_config WHERE status = 1 ORDER BY id")
    List<JobConfig> listEnabled();

    /** 新增 */
    @Insert("INSERT INTO t_job_config (job_key, job_name, job_group, cron, param, status) "
            + "VALUES (#{jobKey}, #{jobName}, #{jobGroup}, #{cron}, #{param}, #{status})")
    int insert(JobConfig config);

    /** 修改 */
    @Update("UPDATE t_job_config SET job_key=#{jobKey}, job_name=#{jobName}, job_group=#{jobGroup}, "
            + "cron=#{cron}, param=#{param}, status=#{status} WHERE id=#{id}")
    int update(JobConfig config);

    /** 删除 */
    @Delete("DELETE FROM t_job_config WHERE id = #{id}")
    int deleteById(Long id);
}