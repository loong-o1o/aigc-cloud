package com.aigc.business;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * AIGC 平台 C 端业务服务启动类
 *
 * <p>核心职责：
 * <ul>
 *   <li>用户注册/登录/个人信息管理</li>
 *   <li>文本/图像/音频/视频创作业务编排</li>
 *   <li>SSE 长连接管理（订阅任务状态）</li>
 *   <li>作品库管理（收藏、标签、分享、删除）</li>
 *   <li>配额查询与展示</li>
 * </ul>
 */
@SpringBootApplication
@EnableDiscoveryClient
public class AigcBusinessApplication {

    public static void main(String[] args) {
        SpringApplication.run(AigcBusinessApplication.class, args);
    }
}
