package com.aigc.business.controller;

import com.aigc.base.result.PageResult;
import com.aigc.base.result.Result;
import com.aigc.business.domain.Works;
import com.aigc.business.service.WorksService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * 作品库 Controller
 */
@RestController
@RequestMapping("/api/v1/works")
@RequiredArgsConstructor
public class WorksController {

    private final WorksService worksService;

    /** 分页查询作品列表 */
    @GetMapping
    public Mono<Result<PageResult<Works>>> listWorks(
            @RequestHeader(value = "X-User-Id") Long userId,
            @RequestHeader(value = "X-Tenant-Id", defaultValue = "0") Long tenantId,
            @RequestParam(required = false) String workType,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return worksService.listWorks(userId, tenantId, workType, tag, pageNum, pageSize)
                .map(Result::success);
    }

    /** 为作品添加标签 */
    @PutMapping("/{workId}/tags")
    public Mono<Result<Void>> tagWorks(
            @PathVariable Long workId,
            @RequestBody Map<String, String> request,
            @RequestHeader(value = "X-User-Id") Long userId) {
        return worksService.tagWorks(workId, userId, request.get("tags"))
                .thenReturn(Result.<Void>success(null));
    }

    /** 删除作品 */
    @DeleteMapping("/{workId}")
    public Mono<Result<Void>> deleteWorks(
            @PathVariable Long workId,
            @RequestHeader(value = "X-User-Id") Long userId) {
        return worksService.deleteWorks(workId, userId)
                .thenReturn(Result.<Void>success(null));
    }

    /** 生成分享链接 */
    @PostMapping("/{workId}/share")
    public Mono<Result<String>> shareWorks(
            @PathVariable Long workId,
            @RequestHeader(value = "X-User-Id") Long userId) {
        return worksService.shareWorks(workId, userId).map(Result::success);
    }
}
