package com.campus.dish.dto;

import com.campus.dish.entity.Tag;

public record TagVO(Long id, String name, String type) {

    public static TagVO from(Tag tag) {
        return new TagVO(tag.getId(), tag.getName(), tag.getType());
    }
}