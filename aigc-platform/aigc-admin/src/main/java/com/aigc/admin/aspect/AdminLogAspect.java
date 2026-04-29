package com.aigc.admin.aspect;

import com.aigc.admin.annotation.AdminLog;
import com.aigc.admin.domain.AdminOperationLog;
import com.aigc.admin.mapper.AdminOperationLogMapper;
import com.aigc.tools.json.JsonUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 管理员操作日志切面
 *
 * <p>拦截所有标注 {@link AdminLog} 的方法，
 * 自动记录操作人、操作内容、请求参数、操作结果。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AdminLogAspect {

    private final AdminOperationLogMapper operationLogMapper;

    @Around("@annotation(adminLog)")
    public Object around(ProceedingJoinPoint joinPoint, AdminLog adminLog) throws Throwable {
        long startTime = System.currentTimeMillis();
        AdminOperationLog opLog = new AdminOperationLog();

        // 获取当前管理员信息
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            opLog.setAdminId(parseLong(auth.getName()));
            opLog.setAdminAccount(auth.getName());
        }

        // 获取请求信息
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            opLog.setMethod(request.getMethod());
            opLog.setRequestPath(request.getRequestURI());
            opLog.setClientIp(getClientIp(request));
        }

        opLog.setOperation(adminLog.value());

        // 记录请求参数（简化：取方法参数的 JSON 表示，脱敏）
        try {
            Object[] args = joinPoint.getArgs();
            if (args != null && args.length > 0) {
                String params = JsonUtils.toJson(args[0]);
                // 脱敏：移除 password 字段
                params = params.replaceAll("\"password\"\\s*:\\s*\"[^\"]*\"", "\"password\":\"***\"");
                opLog.setRequestParams(params.length() > 1000 ? params.substring(0, 1000) : params);
            }
        } catch (Exception ignored) {}

        // 执行目标方法
        try {
            Object result = joinPoint.proceed();
            opLog.setResult("SUCCESS");
            opLog.setCostMs(System.currentTimeMillis() - startTime);
            saveLogAsync(opLog);
            return result;
        } catch (Throwable e) {
            opLog.setResult("FAILED");
            opLog.setErrorMessage(e.getMessage());
            opLog.setCostMs(System.currentTimeMillis() - startTime);
            saveLogAsync(opLog);
            throw e;
        }
    }

    private void saveLogAsync(AdminOperationLog opLog) {
        try {
            operationLogMapper.insert(opLog);
        } catch (Exception e) {
            log.error("[AdminLogAspect] Failed to save operation log", e);
        }
    }

    private Long parseLong(String value) {
        try { return Long.parseLong(value); } catch (Exception e) { return null; }
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
