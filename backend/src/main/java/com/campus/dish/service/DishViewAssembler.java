package com.campus.dish.service;

import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.TagVO;
import com.campus.dish.entity.Canteen;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.DishTag;
import com.campus.dish.entity.Stall;
import com.campus.dish.entity.Tag;
import com.campus.dish.mapper.CanteenMapper;
import com.campus.dish.mapper.DishTagMapper;
import com.campus.dish.mapper.StallMapper;
import com.campus.dish.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Dish → DishListVO 组装：批量补齐窗口名、食堂名、标签，避免列表 N+1 查询。
 */
@Component
@RequiredArgsConstructor
public class DishViewAssembler {

    private final StallMapper stallMapper;
    private final CanteenMapper canteenMapper;
    private final TagMapper tagMapper;
    private final DishTagMapper dishTagMapper;

    public List<TagVO> tagsOf(Long dishId) {
        List<Long> tagIds = dishTagMapper.selectTagIdsByDishId(dishId);
        if (tagIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Tag> tagMap = loadTagMap();
        return tagIds.stream().map(tagMap::get).filter(Objects::nonNull).map(TagVO::from).toList();
    }

    public DishListVO toVO(Dish dish) {
        return toVOList(List.of(dish)).get(0);
    }

    public List<DishListVO> toVOList(List<Dish> dishes) {
        if (dishes == null || dishes.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> stallIds = dishes.stream().map(Dish::getStallId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> canteenIds = dishes.stream().map(Dish::getCanteenId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Stall> stallMap = stallIds.isEmpty() ? Map.of()
                : stallMapper.selectBatchIds(stallIds).stream().collect(Collectors.toMap(Stall::getId, Function.identity()));
        Map<Long, Canteen> canteenMap = canteenIds.isEmpty() ? Map.of()
                : canteenMapper.selectBatchIds(canteenIds).stream().collect(Collectors.toMap(Canteen::getId, Function.identity()));

        List<Long> dishIds = dishes.stream().map(Dish::getId).toList();
        Map<Long, List<Long>> dishTagIds = new HashMap<>();
        for (DishTag dt : dishTagMapper.selectByDishIds(dishIds)) {
            dishTagIds.computeIfAbsent(dt.getDishId(), k -> new ArrayList<>()).add(dt.getTagId());
        }
        Map<Long, Tag> tagMap = loadTagMap();

        return dishes.stream().map(d -> {
            Stall stall = stallMap.get(d.getStallId());
            Canteen canteen = canteenMap.get(d.getCanteenId());
            List<TagVO> tags = dishTagIds.getOrDefault(d.getId(), List.of()).stream()
                    .map(tagMap::get).filter(Objects::nonNull).map(TagVO::from).toList();
            return new DishListVO(
                    d.getId(), d.getName(), d.getPrice(), d.getCoverImg(), d.getCategory(), d.getSpicyLevel(),
                    d.getAvgScore(), d.getReviewCount(), d.getFavoriteCount(), d.getStatus(),
                    d.getStallId(), stall != null ? stall.getName() : null,
                    d.getCanteenId(), canteen != null ? canteen.getName() : null,
                    tags
            );
        }).collect(Collectors.toList());
    }

    private Map<Long, Tag> loadTagMap() {
        Map<Long, Tag> map = new LinkedHashMap<>();
        for (Tag tag : tagMapper.selectList(null)) {
            map.put(tag.getId(), tag);
        }
        return map;
    }
}