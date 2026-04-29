package com.aigc.base.query;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 统一分页查询参数基类
 */
@Data
public class BasePageQuery {

    /** 页码（从1开始） */
    @Min(value = 1, message = "页码最小为1")
    private long pageNum = 1;

    /** 每页大小 */
    @Min(value = 1, message = "每页大小最小为1")
    @Max(value = 100, message = "每页大小最大为100")
    private long pageSize = 10;

    /** 排序字段（防SQL注入，子类需校验） */
    private String orderBy;

    /** 排序方向：asc/desc */
    private String orderDirection = "desc";
}
