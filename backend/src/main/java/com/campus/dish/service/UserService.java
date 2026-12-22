package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.common.BusinessException;
import com.campus.dish.dto.TagVO;
import com.campus.dish.dto.TasteUpdateRequest;
import com.campus.dish.dto.TasteVO;
import com.campus.dish.dto.UpdateProfileRequest;
import com.campus.dish.dto.UserStatsVO;
import com.campus.dish.dto.UserVO;
import com.campus.dish.entity.Favorite;
import com.campus.dish.entity.Review;
import com.campus.dish.entity.Tag;
import com.campus.dish.entity.User;
import com.campus.dish.entity.UserTaste;
import com.campus.dish.mapper.FavoriteMapper;
import com.campus.dish.mapper.ReviewMapper;
import com.campus.dish.mapper.TagMapper;
import com.campus.dish.mapper.UserMapper;
import com.campus.dish.mapper.UserTasteMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final UserTasteMapper userTasteMapper;
    private final ReviewMapper reviewMapper;
    private final FavoriteMapper favoriteMapper;
    private final TagMapper tagMapper;
    private final StatsSyncService statsSyncService;

    public TasteVO getTaste() {
        LoginUser loginUser = UserContext.require();
        UserTaste taste = userTasteMapper.selectById(loginUser.id());
        if (taste == null) {
            statsSyncService.syncUserTaste(loginUser.id());
            taste = userTasteMapper.selectById(loginUser.id());
        }
        return toTasteVO(taste);
    }

    @Transactional(rollbackFor = Exception.class)
    public TasteVO updateTaste(TasteUpdateRequest req) {
        LoginUser loginUser = UserContext.require();
        UserTaste old = userTasteMapper.selectById(loginUser.id());
        if (old == null) {
            statsSyncService.syncUserTaste(loginUser.id());
            old = userTasteMapper.selectById(loginUser.id());
        }
        BigDecimal priceMin = req.priceMin() != null ? req.priceMin() : old.getPriceMin();
        BigDecimal priceMax = req.priceMax() != null ? req.priceMax() : old.getPriceMax();
        if (priceMin != null && priceMax != null && priceMin.compareTo(priceMax) > 0) {
            throw BusinessException.of("最低价不能高于最高价");
        }
        UserTaste update = new UserTaste();
        update.setUserId(loginUser.id());
        if (req.spicyPref() != null) {
            update.setSpicyPref(req.spicyPref());
        }
        if (req.priceMin() != null) {
            update.setPriceMin(req.priceMin());
        }
        if (req.priceMax() != null) {
            update.setPriceMax(req.priceMax());
        }
        if (req.preferTagIds() != null) {
            String csv = req.preferTagIds().stream().filter(java.util.Objects::nonNull)
                    .distinct().map(String::valueOf).collect(Collectors.joining(","));
            update.setPreferTags(csv);
        }
        userTasteMapper.updateById(update);
        return toTasteVO(userTasteMapper.selectById(loginUser.id()));
    }

    @Transactional(rollbackFor = Exception.class)
    public UserVO updateProfile(UpdateProfileRequest req) {
        LoginUser loginUser = UserContext.require();
        User old = userMapper.selectById(loginUser.id());
        if (old == null) {
            throw BusinessException.notFound("用户不存在");
        }
        User update = new User();
        update.setId(loginUser.id());
        if (req.nickname() != null) {
            if (!StringUtils.hasText(req.nickname())) {
                throw BusinessException.of("昵称不能为空");
            }
            update.setNickname(req.nickname().trim());
        }
        if (req.avatar() != null) {
            update.setAvatar(req.avatar());
        }
        if (req.phone() != null) {
            update.setPhone(req.phone());
        }
        userMapper.updateById(update);
        return UserVO.from(userMapper.selectById(loginUser.id()));
    }

    public UserStatsVO stats() {
        LoginUser loginUser = UserContext.require();
        List<Review> mine = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                .eq(Review::getUserId, loginUser.id()));
        long reviewCount = mine.size();
        long approvedCount = mine.stream().filter(r -> r.getStatus() != null && r.getStatus() == 1).count();
        long likeReceived = mine.stream().mapToLong(r -> r.getLikeCount() == null ? 0 : r.getLikeCount()).sum();

        BigDecimal avgScore = BigDecimal.ZERO;
        if (!mine.isEmpty()) {
            BigDecimal sum = mine.stream().map(Review::getScoreOverall)
                    .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            avgScore = sum.divide(BigDecimal.valueOf(mine.size()), 2, RoundingMode.HALF_UP);
        } else {
            UserTaste taste = userTasteMapper.selectById(loginUser.id());
            if (taste != null && taste.getAvgScoreGiven() != null) {
                avgScore = taste.getAvgScoreGiven();
            }
        }

        Long favoriteCount = favoriteMapper.selectCount(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, loginUser.id()));
        return new UserStatsVO(reviewCount, approvedCount, favoriteCount == null ? 0 : favoriteCount, avgScore, likeReceived);
    }

    private TasteVO toTasteVO(UserTaste t) {
        if (t == null) {
            throw BusinessException.notFound("口味画像不存在");
        }
        List<Long> ids = DishService.parseIds(t.getPreferTags());
        List<TagVO> tags = new ArrayList<>();
        if (!ids.isEmpty()) {
            Map<Long, Tag> map = tagMapper.selectBatchIds(ids).stream()
                    .collect(Collectors.toMap(Tag::getId, Function.identity(), (a, b) -> a));
            for (Long id : ids) {
                Tag tag = map.get(id);
                if (tag != null) {
                    tags.add(TagVO.from(tag));
                }
            }
        }
        return new TasteVO(t.getUserId(), t.getSpicyPref(), t.getPriceMin(), t.getPriceMax(),
                tags, t.getAvgScoreGiven(), t.getReviewCount(), t.getUpdateTime());
    }
}