package com.aigc.base.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 计费模式枚举
 */
@Getter
@RequiredArgsConstructor
public enum BillingMode {

    TOKEN("token", "按Token计费（输入+输出）"),
    COUNT("count", "按调用次数计费"),
    RESOURCE("resource", "按资源消耗计费（时长/分辨率）");

    private final String code;
    private final String desc;
}
