package com.aigc.base.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 多租户实体基类
 * <p>
 * 需要租户隔离的实体继承此类。
 * MyBatis-Plus 多租户插件会自动在查询中注入 tenant_id 条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class BaseTenantEntity extends BaseEntity {

    /**
     * 租户ID
     * <p>
     * 由 MyBatis-Plus TenantLineInnerInterceptor 自动注入查询条件。
     * 插入时从 TenantContext 获取并自动填充。
     */
    @TableField(value = "tenant_id")
    private Long tenantId;
}
