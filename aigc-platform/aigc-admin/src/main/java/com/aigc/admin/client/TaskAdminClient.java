package com.aigc.admin.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * aigc-task 管理客户端
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskAdminClient {

    private final RestTemplate restTemplate;

    @Value("${aigc.services.task-url:http://aigc-task}")
    private String taskServiceUrl;

    /** 查询任务状态（含原始错误，管理员可见） */
    public Map getTaskDetail(String taskId) {
        return restTemplate.getForObject(
                taskServiceUrl + "/api/v1/task/" + taskId + "/status",
                Map.class);
    }
}
