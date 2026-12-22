package com.campus.dish.dto;

import com.campus.dish.entity.Notice;

import java.time.LocalDateTime;

public record NoticeVO(
        Long id,
        String title,
        String content,
        String coverImg,
        String type,
        Integer sort,
        Integer status,
        LocalDateTime createTime
) {
    public static NoticeVO from(Notice n) {
        return new NoticeVO(n.getId(), n.getTitle(), n.getContent(), n.getCoverImg(),
                n.getType(), n.getSort(), n.getStatus(), n.getCreateTime());
    }
}