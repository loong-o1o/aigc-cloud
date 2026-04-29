package com.aigc.business.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.BizException;
import com.aigc.base.result.PageResult;
import com.aigc.business.domain.Works;
import com.aigc.business.mapper.WorksMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

/**
 * 作品库管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorksService {

    private final WorksMapper worksMapper;

    /**
     * 保存作品（创作完成后调用）
     */
    public Mono<Works> saveWorks(Works works) {
        return Mono.fromCallable(() -> {
            worksMapper.insert(works);
            return works;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * 分页查询作品列表
     */
    public Mono<PageResult<Works>> listWorks(Long userId, Long tenantId, String workType,
                                              String tag, int pageNum, int pageSize) {
        return Mono.fromCallable(() -> {
            LambdaQueryWrapper<Works> wrapper = new LambdaQueryWrapper<Works>()
                    .eq(Works::getUserId, userId)
                    .eq(Works::getTenantId, tenantId)
                    .eq(workType != null, Works::getWorkType, workType)
                    .like(tag != null, Works::getTags, tag)
                    .eq(Works::getDeleted, 0)
                    .orderByDesc(Works::getCreateTime);

            IPage<Works> page = worksMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
            return PageResult.of(pageNum, pageSize, page.getTotal(), page.getRecords());
        }).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * 为作品添加标签
     */
    public Mono<Void> tagWorks(Long workId, Long userId, String tags) {
        return Mono.fromCallable(() -> {
            Works works = worksMapper.selectById(workId);
            if (works == null || !works.getUserId().equals(userId)) {
                throw new BizException(ErrorCode.NOT_FOUND, "作品不存在");
            }
            worksMapper.update(null, new LambdaUpdateWrapper<Works>()
                    .eq(Works::getId, workId)
                    .set(Works::getTags, tags));
            return null;
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    /**
     * 删除作品（逻辑删除）
     */
    public Mono<Void> deleteWorks(Long workId, Long userId) {
        return Mono.fromCallable(() -> {
            Works works = worksMapper.selectById(workId);
            if (works == null || !works.getUserId().equals(userId)) {
                throw new BizException(ErrorCode.NOT_FOUND, "作品不存在");
            }
            worksMapper.update(null, new LambdaUpdateWrapper<Works>()
                    .eq(Works::getId, workId)
                    .set(Works::getDeleted, 1));
            return null;
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    /**
     * 生成分享链接（有效期 7 天）
     */
    public Mono<String> shareWorks(Long workId, Long userId) {
        return Mono.fromCallable(() -> {
            Works works = worksMapper.selectById(workId);
            if (works == null || !works.getUserId().equals(userId)) {
                throw new BizException(ErrorCode.NOT_FOUND, "作品不存在");
            }
            String shareCode = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            long expireAt = System.currentTimeMillis() + 7L * 24 * 3600 * 1000;
            worksMapper.update(null, new LambdaUpdateWrapper<Works>()
                    .eq(Works::getId, workId)
                    .set(Works::getShareCode, shareCode)
                    .set(Works::getShareExpireAt, expireAt));
            return "/share/" + shareCode;
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
