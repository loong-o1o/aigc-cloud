package com.aigc.billing.mapper;

import com.aigc.billing.domain.UsageRecord;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface UsageRecordMapper extends BaseMapper<UsageRecord> {

    /**
     * 按用户和日期范围汇总用量
     */
    @Select("SELECT model_type, billing_mode, " +
            "SUM(input_tokens) as total_input_tokens, " +
            "SUM(output_tokens) as total_output_tokens, " +
            "SUM(call_count) as total_calls, " +
            "SUM(cost) as total_cost " +
            "FROM usage_record " +
            "WHERE user_id = #{userId} AND tenant_id = #{tenantId} " +
            "AND billing_date BETWEEN #{startDate} AND #{endDate} " +
            "AND deleted = 0 " +
            "GROUP BY model_type, billing_mode")
    List<Map<String, Object>> sumByUserAndDateRange(
            @Param("userId") Long userId,
            @Param("tenantId") Long tenantId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    /**
     * 检查事件 ID 是否已处理（幂等检查）
     */
    @Select("SELECT COUNT(1) FROM usage_record WHERE event_id = #{eventId} AND deleted = 0")
    int countByEventId(@Param("eventId") String eventId);
}
