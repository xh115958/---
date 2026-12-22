package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.common.BusinessException;
import com.campus.dish.dto.CanteenRequest;
import com.campus.dish.dto.CanteenVO;
import com.campus.dish.entity.Canteen;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.Stall;
import com.campus.dish.mapper.CanteenMapper;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.StallMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CanteenService {

    private static final String PUBLIC_LIST_KEY = "canteens:public";

    private final CanteenMapper canteenMapper;
    private final StallMapper stallMapper;
    private final DishMapper dishMapper;
    private final CacheService cacheService;

    /** 公开：营业中的食堂（缓存 5 分钟，变更时主动失效） */
    public List<CanteenVO> listPublic() {
        List<CanteenVO> cached = cacheService.get(PUBLIC_LIST_KEY, new TypeReference<List<CanteenVO>>() {
        });
        if (cached != null) {
            return cached;
        }
        List<Canteen> list = canteenMapper.selectList(Wrappers.<Canteen>lambdaQuery()
                .eq(Canteen::getStatus, 1)
                .orderByAsc(Canteen::getSort)
                .orderByAsc(Canteen::getId));
        List<CanteenVO> vo = toVOList(list);
        cacheService.put(PUBLIC_LIST_KEY, vo, Duration.ofMinutes(5));
        return vo;
    }

    /** 管理端：全部食堂（含停业） */
    public List<CanteenVO> listAll() {
        List<Canteen> list = canteenMapper.selectList(Wrappers.<Canteen>lambdaQuery()
                .orderByAsc(Canteen::getSort)
                .orderByAsc(Canteen::getId));
        return toVOList(list);
    }

    public CanteenVO detail(Long id) {
        return toVO(requireCanteen(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public CanteenVO create(CanteenRequest req) {
        Long exists = canteenMapper.selectCount(Wrappers.<Canteen>lambdaQuery().eq(Canteen::getName, req.name()));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("食堂名称已存在");
        }
        Canteen c = new Canteen();
        c.setName(req.name());
        c.setAddress(req.address());
        c.setFloor(req.floor() != null ? req.floor() : 1);
        c.setOpenTime(req.openTime());
        c.setCloseTime(req.closeTime());
        c.setCoverImg(req.coverImg());
        c.setDescription(req.description());
        c.setSort(req.sort() != null ? req.sort() : 0);
        c.setStatus(req.status() != null ? req.status() : 1);
        canteenMapper.insert(c);
        cacheService.evict(PUBLIC_LIST_KEY);
        return toVO(canteenMapper.selectById(c.getId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public CanteenVO update(Long id, CanteenRequest req) {
        Canteen old = requireCanteen(id);
        if (!old.getName().equals(req.name())) {
            Long exists = canteenMapper.selectCount(Wrappers.<Canteen>lambdaQuery()
                    .eq(Canteen::getName, req.name()).ne(Canteen::getId, id));
            if (exists != null && exists > 0) {
                throw BusinessException.conflict("食堂名称已存在");
            }
        }
        Canteen c = new Canteen();
        c.setId(id);
        c.setName(req.name());
        if (req.address() != null) {
            c.setAddress(req.address());
        }
        if (req.floor() != null) {
            c.setFloor(req.floor());
        }
        if (req.openTime() != null) {
            c.setOpenTime(req.openTime());
        }
        if (req.closeTime() != null) {
            c.setCloseTime(req.closeTime());
        }
        if (req.coverImg() != null) {
            c.setCoverImg(req.coverImg());
        }
        if (req.description() != null) {
            c.setDescription(req.description());
        }
        if (req.sort() != null) {
            c.setSort(req.sort());
        }
        if (req.status() != null) {
            c.setStatus(req.status());
        }
        canteenMapper.updateById(c);
        cacheService.evict(PUBLIC_LIST_KEY);
        return toVO(canteenMapper.selectById(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireCanteen(id);
        Long stalls = stallMapper.selectCount(Wrappers.<Stall>lambdaQuery().eq(Stall::getCanteenId, id));
        if (stalls != null && stalls > 0) {
            throw BusinessException.conflict("该食堂下还有窗口，无法删除");
        }
        canteenMapper.deleteById(id);
        cacheService.evict(PUBLIC_LIST_KEY);
    }

    private Canteen requireCanteen(Long id) {
        Canteen c = canteenMapper.selectById(id);
        if (c == null) {
            throw BusinessException.notFound("食堂不存在");
        }
        return c;
    }

    private List<CanteenVO> toVOList(List<Canteen> list) {
        List<CanteenVO> result = new ArrayList<>();
        for (Canteen c : list) {
            result.add(toVO(c));
        }
        return result;
    }

    private CanteenVO toVO(Canteen c) {
        long stallCount = 0;
        long dishCount = 0;
        if (StringUtils.hasText(c.getName())) {
            stallCount = count(stallMapper.selectCount(Wrappers.<Stall>lambdaQuery().eq(Stall::getCanteenId, c.getId())));
            dishCount = count(dishMapper.selectCount(Wrappers.<Dish>lambdaQuery()
                    .eq(Dish::getCanteenId, c.getId()).eq(Dish::getStatus, 1)));
        }
        return new CanteenVO(c.getId(), c.getName(), c.getAddress(), c.getFloor(), c.getOpenTime(), c.getCloseTime(),
                c.getCoverImg(), c.getDescription(), c.getSort(), c.getStatus(), stallCount, dishCount);
    }

    private long count(Long value) {
        return value == null ? 0 : value;
    }
}