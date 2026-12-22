package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.BusinessException;
import com.campus.dish.common.PageResult;
import com.campus.dish.dto.NoticeRequest;
import com.campus.dish.dto.NoticeVO;
import com.campus.dish.entity.Notice;
import com.campus.dish.mapper.NoticeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticeService {

    private final NoticeMapper noticeMapper;

    /** 公开：已发布（status=1）的公告 / 轮播 */
    public List<NoticeVO> listPublic(String type, Integer limit) {
        int size = limit == null || limit < 1 ? 5 : Math.min(limit, 20);
        return noticeMapper.selectList(Wrappers.<Notice>lambdaQuery()
                        .eq(Notice::getStatus, 1)
                        .eq(StringUtils.hasText(type), Notice::getType, type)
                        .orderByAsc(Notice::getSort)
                        .orderByDesc(Notice::getCreateTime)
                        .last("LIMIT " + size))
                .stream().map(NoticeVO::from).toList();
    }

    public PageResult<NoticeVO> adminPage(String type, Integer status, Integer page, Integer size) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        Page<Notice> p = noticeMapper.selectPage(new Page<>(pageNo, pageSize), Wrappers.<Notice>lambdaQuery()
                .eq(StringUtils.hasText(type), Notice::getType, type)
                .eq(status != null, Notice::getStatus, status)
                .orderByAsc(Notice::getSort)
                .orderByDesc(Notice::getCreateTime));
        return PageResult.of(p.getRecords().stream().map(NoticeVO::from).toList(),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public NoticeVO create(NoticeRequest req) {
        Notice n = new Notice();
        n.setTitle(req.title());
        n.setContent(req.content());
        n.setCoverImg(req.coverImg());
        n.setType(StringUtils.hasText(req.type()) ? req.type() : "NOTICE");
        n.setSort(req.sort() != null ? req.sort() : 0);
        n.setStatus(req.status() != null ? req.status() : 1);
        noticeMapper.insert(n);
        return NoticeVO.from(noticeMapper.selectById(n.getId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public NoticeVO update(Long id, NoticeRequest req) {
        requireNotice(id);
        Notice n = new Notice();
        n.setId(id);
        n.setTitle(req.title());
        if (req.content() != null) {
            n.setContent(req.content());
        }
        if (req.coverImg() != null) {
            n.setCoverImg(req.coverImg());
        }
        if (StringUtils.hasText(req.type())) {
            n.setType(req.type());
        }
        if (req.sort() != null) {
            n.setSort(req.sort());
        }
        if (req.status() != null) {
            n.setStatus(req.status());
        }
        noticeMapper.updateById(n);
        return NoticeVO.from(noticeMapper.selectById(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireNotice(id);
        noticeMapper.deleteById(id);
    }

    private void requireNotice(Long id) {
        if (noticeMapper.selectById(id) == null) {
            throw BusinessException.notFound("公告不存在");
        }
    }
}