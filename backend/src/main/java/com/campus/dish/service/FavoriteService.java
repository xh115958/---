package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.BusinessException;
import com.campus.dish.common.PageResult;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.Favorite;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.FavoriteMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final DishMapper dishMapper;
    private final DishViewAssembler assembler;
    private final StatsSyncService statsSyncService;

    public PageResult<DishListVO> page(Integer page, Integer size) {
        LoginUser user = UserContext.require();
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        Page<Favorite> fp = favoriteMapper.selectPage(new Page<>(pageNo, pageSize), Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, user.id())
                .orderByDesc(Favorite::getCreateTime)
                .orderByDesc(Favorite::getId));
        List<Long> dishIds = fp.getRecords().stream().map(Favorite::getDishId).toList();
        if (dishIds.isEmpty()) {
            return PageResult.of(List.of(), fp.getTotal(), fp.getCurrent(), fp.getSize());
        }
        Map<Long, Dish> dishMap = dishMapper.selectBatchIds(dishIds).stream()
                .collect(Collectors.toMap(Dish::getId, Function.identity(), (a, b) -> a));
        // 保持收藏顺序
        List<Dish> ordered = dishIds.stream().map(dishMap::get).filter(Objects::nonNull).toList();
        return PageResult.of(assembler.toVOList(ordered), fp.getTotal(), fp.getCurrent(), fp.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public void add(Long dishId) {
        LoginUser user = UserContext.require();
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        Long exists = favoriteMapper.selectCount(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, user.id()).eq(Favorite::getDishId, dishId));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("已收藏该菜品");
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(user.id());
        favorite.setDishId(dishId);
        favoriteMapper.insert(favorite);
        statsSyncService.syncDishFavoriteCount(dishId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void remove(Long dishId) {
        LoginUser user = UserContext.require();
        int rows = favoriteMapper.delete(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, user.id()).eq(Favorite::getDishId, dishId));
        if (rows > 0) {
            statsSyncService.syncDishFavoriteCount(dishId);
        }
    }
}