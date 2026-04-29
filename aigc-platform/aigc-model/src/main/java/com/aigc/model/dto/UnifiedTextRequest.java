package com.aigc.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 统一文本生成请求
 *
 * <p>屏蔽各厂商参数差异，上层服务只需填写此统一参数，
 * 由适配器层负责转换为厂商特定参数。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnifiedTextRequest {

    /** 平台内部模型ID（如 doubao-pro-32k） */
    private String modelId;

    /** 用户输入的提示词（单轮对话时使用） */
    private String prompt;

    /** 系统提示词（设定 AI 角色和行为） */
    private String systemPrompt;

    /** 多轮对话历史（多轮对话时使用，与 prompt 二选一） */
    private List<ChatMessage> messages;

    /** 温度参数（0.0-2.0，控制随机性，默认 0.7） */
    @Builder.Default
    private Double temperature = 0.7;

    /** 最大输出 Token 数 */
    private Integer maxTokens;

    /** Top-P 采样（0.0-1.0，默认 1.0） */
    @Builder.Default
    private Double topP = 1.0;

    /** 是否流式输出（默认 true） */
    @Builder.Default
    private Boolean stream = true;

    /** 链路追踪 ID（从请求 Header 传入） */
    private String traceId;

    /** 用户 ID（用于日志记录） */
    private Long userId;

    /** 租户 ID */
    private Long tenantId;

    /** 扩展参数（厂商特定参数，优先级高于映射规则） */
    private Map<String, Object> extraParams;

    /**
     * 对话消息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChatMessage {
        /** 角色：system / user / assistant */
        private String role;
        /** 消息内容 */
        private String content;
    }
}
