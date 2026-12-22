package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.common.BusinessException;
import com.campus.dish.dto.StallRequest;
import com.campus.dish.dto.StallVO;
import com.campus.dish.entity.Canteen;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.Stall;
import com.campus.dish.mapper.CanteenMapper;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.StallMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StallService {

    private final StallMapper stallMapper;
    private final CanteenMapper canteenMapper;
    private final DishMapper dishMapper;

    /** 公开：某食堂下的营业窗口 */
    public List<StallVO> listByCanteen(Long canteenId) {
        List<Stall> list = stallMapper.selectList(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getCanteenId, canteenId)
                .eq(Stall::getStatus, 1)
                .orderByAsc(Stall::getId));
        return toVOList(list);
    }

    /** 管理端：全部窗口（含关闭），支持按食堂、名称筛选 */
    public List<StallVO> listAll(Long canteenId, String keyword) {
        List<Stall> list = stallMapper.selectList(Wrappers.<Stall>lambdaQuery()
                .eq(canteenId != null, Stall::getCanteenId, canteenId)
                .like(StringUtils.hasText(keyword), Stall::getName, keyword)
                .orderByAsc(Stall::getCanteenId)
                .orderByAsc(Stall::getId));
        return toVOList(list);
    }

    public StallVO detail(Long id) {
        return toVO(requireStall(id));
    }

    /** 商家自己的窗口 */
    public List<StallVO> listByOwner(Long ownerId) {
        List<Stall> list = stallMapper.selectList(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getOwnerId, ownerId)
                .orderByAsc(Stall::getId));
        return toVOList(list);
    }

    @Transactional(rollbackFor = Exception.class)
    public StallVO create(StallRequest req) {
        Canteen canteen = canteenMapper.selectById(req.canteenId());
        if (canteen == null) {
            throw BusinessException.notFound("所属食堂不存在");
        }
        Stall s = new Stall();
        s.setCanteenId(req.canteenId());
        s.setOwnerId(req.ownerId());
        s.setName(req.name());
        s.setDescription(req.description());
        s.setCoverImg(req.coverImg());
        s.setStatus(req.status() != null ? req.status() : 1);
        stallMapper.insert(s);
        return toVO(stallMapper.selectById(s.getId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public StallVO update(Long id, StallRequest req) {
        requireStall(id);
        if (req.canteenId() != null) {
            Canteen canteen = canteenMapper.selectById(req.canteenId());
            if (canteen == null) {
                throw BusinessException.notFound("所属食堂不存在");
            }
        }
        Stall s = new Stall();
        s.setId(id);
        s.setCanteenId(req.canteenId());
        s.setOwnerId(req.ownerId());
        s.setName(req.name());
        if (req.description() != null) {
            s.setDescription(req.description());
        }
        if (req.coverImg() != null) {
            s.setCoverImg(req.coverImg());
        }
        if (req.status() != null) {
            s.setStatus(req.status());
        }
        stallMapper.updateById(s);
        return toVO(stallMapper.selectById(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireStall(id);
        Long dishes = dishMapper.selectCount(Wrappers.<Dish>lambdaQuery().eq(Dish::getStallId, id));
        if (dishes != null && dishes > 0) {
            throw BusinessException.conflict("该窗口下还有菜品，无法删除");
        }
        stallMapper.deleteById(id);
    }

    private Stall requireStall(Long id) {
        Stall s = stallMapper.selectById(id);
        if (s == null) {
            throw BusinessException.notFound("窗口不存在");
        }
        return s;
    }

    private List<StallVO> toVOList(List<Stall> list) {
        if (list.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, String> canteenNames = new HashMap<>();
        List<Long> canteenIds = list.stream().map(Stall::getCanteenId).filter(Objects::nonNull).distinct().toList();
        if (!canteenIds.isEmpty()) {
            for (Canteen c : canteenMapper.selectBatchIds(canteenIds)) {
                canteenNames.put(c.getId(), c.getName());
            }
        }
        Map<Long, Long> dishCounts = new HashMap<>();
        for (Dish d : dishMapper.selectList(Wrappers.<Dish>lambdaQuery()
                .in(Dish::getStallId, list.stream().map(Stall::getId).toList())
                .eq(Dish::getStatus, 1))) {
            dishCounts.merge(d.getStallId(), 1L, Long::sum);
        }
        return list.stream().map(s -> toVO(s, canteenNames.get(s.getCanteenId()), dishCounts.getOrDefault(s.getId(), 0L)))
                .collect(Collectors.toList());
    }

    private StallVO toVO(Stall s) {
        Canteen c = canteenMapper.selectById(s.getCanteenId());
        Long count = dishMapper.selectCount(Wrappers.<Dish>lambdaQuery()
                .eq(Dish::getStallId, s.getId()).eq(Dish::getStatus, 1));
        return toVO(s, c != null ? c.getName() : null, count == null ? 0 : count);
    }

    private StallVO toVO(Stall s, String canteenName, long dishCount) {
        return new StallVO(s.getId(), s.getCanteenId(), canteenName, s.getOwnerId(), s.getName(),
                s.getDescription(), s.getCoverImg(), s.getStatus(), dishCount, s.getCreateTime());
    }
}