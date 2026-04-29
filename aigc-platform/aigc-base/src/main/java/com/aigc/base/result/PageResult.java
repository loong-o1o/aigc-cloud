package com.aigc.base.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 分页响应结果
 *
 * @param <T> 数据类型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 当前页码（从1开始） */
    private long pageNum;

    /** 每页大小 */
    private long pageSize;

    /** 总记录数 */
    private long total;

    /** 总页数 */
    private long pages;

    /** 数据列表 */
    private List<T> records;

    public static <T> PageResult<T> empty() {
        return PageResult.<T>builder()
                .pageNum(1)
                .pageSize(10)
                .total(0)
                .pages(0)
                .records(Collections.emptyList())
                .build();
    }

    public static <T> PageResult<T> of(long pageNum, long pageSize, long total, List<T> records) {
        long pages = total == 0 ? 0 : (total + pageSize - 1) / pageSize;
        return PageResult.<T>builder()
                .pageNum(pageNum)
                .pageSize(pageSize)
                .total(total)
                .pages(pages)
                .records(records)
                .build();
    }
}
