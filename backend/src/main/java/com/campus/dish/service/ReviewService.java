package com.campus.dish.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.BusinessException;
import com.campus.dish.common.PageResult;
import com.campus.dish.common.ResultCode;
import com.campus.dish.dto.ReviewAuditRequest;
import com.campus.dish.dto.ReviewCreateRequest;
import com.campus.dish.dto.ReviewVO;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.Report;
import com.campus.dish.entity.Review;
import com.campus.dish.entity.ReviewImage;
import com.campus.dish.entity.ReviewLike;
import com.campus.dish.entity.Stall;
import com.campus.dish.entity.User;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.ReportMapper;
import com.campus.dish.mapper.ReviewImageMapper;
import com.campus.dish.mapper.ReviewLikeMapper;
import com.campus.dish.mapper.ReviewMapper;
import com.campus.dish.mapper.StallMapper;
import com.campus.dish.mapper.UserMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final ReviewImageMapper reviewImageMapper;
    private final ReviewLikeMapper reviewLikeMapper;
    private final ReportMapper reportMapper;
    private final DishMapper dishMapper;
    private final UserMapper userMapper;
    private final StallMapper stallMapper;
    private final StatsSyncService statsSyncService;
    private final NotificationService notificationService;
    private final CacheService cacheService;
    private final PointsService pointsService;

    /** 评价状态：0 待审核 1 已通过 2 已拒绝 3 已隐藏 */
    public static final int STATUS_PENDING = 0;
    public static final int STATUS_APPROVED = 1;
    public static final int STATUS_REJECTED = 2;
    public static final int STATUS_HIDDEN = 3;

    /**
     * 发表评价：综合分 = 口味*0.5 + 性价比*0.3 + 卫生*0.2（后端计算），提交后状态为待审核。
     */
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO create(ReviewCreateRequest req) {
        LoginUser loginUser = UserContext.require();
        Dish dish = dishMapper.selectById(req.dishId());
        if (dish == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        if (dish.getStatus() == null || dish.getStatus() != 1) {
            throw BusinessException.of("该菜品已下架，暂不能评价");
        }
        Long exists = reviewMapper.selectCount(Wrappers.<Review>lambdaQuery()
                .eq(Review::getUserId, loginUser.id()).eq(Review::getDishId, req.dishId()));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("你已评价过该菜品，可修改原评价");
        }
        validateImages(req.images());

        Review review = new Review();
        review.setUserId(loginUser.id());
        review.setDishId(req.dishId());
        review.setScoreTaste(req.scoreTaste());
        review.setScorePrice(req.scorePrice());
        review.setScoreHygiene(req.scoreHygiene());
        review.setScoreOverall(calcOverall(req.scoreTaste(), req.scorePrice(), req.scoreHygiene()));
        review.setContent(req.content());
        review.setIsAnonymous(req.isAnonymous() != null ? req.isAnonymous() : 0);
        review.setLikeCount(0);
        review.setStatus(STATUS_PENDING);
        reviewMapper.insert(review);

        saveImages(review.getId(), req.images());
        statsSyncService.syncUserTaste(loginUser.id());
        evictStatsCache();

        return toVO(reviewMapper.selectById(review.getId()), loginUser.id(), false);
    }

    /**
     * 修改自己的评价：重置为待审核，并重算菜品评分（原已通过的评价不再计入）。
     */
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO update(Long id, ReviewCreateRequest req) {
        LoginUser loginUser = UserContext.require();
        Review old = requireReview(id);
        if (!old.getUserId().equals(loginUser.id())) {
            throw BusinessException.forbidden("只能修改自己的评价");
        }
        if (req.dishId() != null && !req.dishId().equals(old.getDishId())) {
            throw BusinessException.of("不能修改评价所属的菜品");
        }
        validateImages(req.images());

        Review update = new Review();
        update.setId(id);
        update.setScoreTaste(req.scoreTaste());
        update.setScorePrice(req.scorePrice());
        update.setScoreHygiene(req.scoreHygiene());
        update.setScoreOverall(calcOverall(req.scoreTaste(), req.scorePrice(), req.scoreHygiene()));
        update.setContent(req.content());
        update.setIsAnonymous(req.isAnonymous() != null ? req.isAnonymous() : old.getIsAnonymous());
        update.setStatus(STATUS_PENDING);
        update.setAuditTime(null);
        // auditRemark 置空：用 UpdateWrapper 显式 set null
        reviewMapper.update(update, Wrappers.<Review>lambdaUpdate()
                .eq(Review::getId, id)
                .set(Review::getAuditRemark, null)
                .set(Review::getAuditTime, null));

        reviewImageMapper.delete(Wrappers.<ReviewImage>lambdaQuery().eq(ReviewImage::getReviewId, id));
        saveImages(id, req.images());

        statsSyncService.syncDishReviewStats(old.getDishId());
        statsSyncService.syncUserTaste(loginUser.id());
        evictStatsCache();

        return toVO(reviewMapper.selectById(id), loginUser.id(), false);
    }

    /**
     * 删除自己的评价（外键级联删除图片与点赞），并重算菜品统计。
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        LoginUser loginUser = UserContext.require();
        Review old = requireReview(id);
        if (!old.getUserId().equals(loginUser.id())) {
            throw BusinessException.forbidden("只能删除自己的评价");
        }
        // 已通过审核的评价被删除：先扣回该评价的积分奖励（要在级联删除 review_like 之前）
        if (old.getStatus() != null && old.getStatus() == STATUS_APPROVED) {
            pointsService.onReviewRevoked(old.getUserId(), old.getId());
        }
        reviewMapper.deleteById(id);
        statsSyncService.syncDishReviewStats(old.getDishId());
        statsSyncService.syncUserTaste(loginUser.id());
        evictStatsCache();
    }

    /**
     * 我的评价分页。
     */
    public PageResult<ReviewVO> mine(Integer page, Integer size, Integer status) {
        LoginUser loginUser = UserContext.require();
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        LambdaQueryWrapper<Review> wrapper = Wrappers.<Review>lambdaQuery()
                .eq(Review::getUserId, loginUser.id())
                .eq(status != null, Review::getStatus, status)
                .orderByDesc(Review::getCreateTime)
                .orderByDesc(Review::getId);
        Page<Review> p = reviewMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageResult.of(toVOList(p.getRecords(), loginUser.id(), true), p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 点赞（同一用户对同一评价只能点一次）。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> like(Long id) {
        LoginUser loginUser = UserContext.require();
        Review review = requireReview(id);
        if (review.getStatus() == null || review.getStatus() != STATUS_APPROVED) {
            throw BusinessException.of("该评价暂不可点赞");
        }
        Long exists = reviewLikeMapper.selectCount(Wrappers.<ReviewLike>lambdaQuery()
                .eq(ReviewLike::getReviewId, id).eq(ReviewLike::getUserId, loginUser.id()));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("已经点过赞了");
        }
        ReviewLike like = new ReviewLike();
        like.setReviewId(id);
        like.setUserId(loginUser.id());
        reviewLikeMapper.insert(like);
        reviewMapper.update(null, Wrappers.<Review>lambdaUpdate()
                .eq(Review::getId, id).setSql("like_count = like_count + 1"));
        // 给评价作者发放获赞积分（自赞不计分，每日上限由 PointsService 控制，幂等）
        pointsService.onReviewLike(review, like);
        Review latest = reviewMapper.selectById(id);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("liked", true);
        result.put("likeCount", latest.getLikeCount());
        return result;
    }

    /**
     * 取消点赞。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> unlike(Long id) {
        LoginUser loginUser = UserContext.require();
        Review review = requireReview(id);
        ReviewLike like = reviewLikeMapper.selectOne(Wrappers.<ReviewLike>lambdaQuery()
                .eq(ReviewLike::getReviewId, id).eq(ReviewLike::getUserId, loginUser.id())
                .last("LIMIT 1"));
        if (like != null) {
            int rows = reviewLikeMapper.deleteById(like.getId());
            if (rows > 0) {
                reviewMapper.update(null, Wrappers.<Review>lambdaUpdate()
                        .eq(Review::getId, id).setSql("like_count = IF(like_count > 0, like_count - 1, 0)"));
                // 取消点赞：扣回曾为该赞发放的获赞积分
                pointsService.onReviewUnlike(review.getUserId(), like.getId());
            }
        }
        Review latest = reviewMapper.selectById(id);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("liked", false);
        result.put("likeCount", latest.getLikeCount());
        return result;
    }

    /**
     * 举报评价：同一用户对同一评价存在待处理举报时不可重复提交。
     */
    @Transactional(rollbackFor = Exception.class)
    public void report(Long id, String reason) {
        LoginUser loginUser = UserContext.require();
        Review review = requireReview(id);
        Long pending = reportMapper.selectCount(Wrappers.<Report>lambdaQuery()
                .eq(Report::getUserId, loginUser.id())
                .eq(Report::getTargetType, "REVIEW")
                .eq(Report::getTargetId, id)
                .eq(Report::getStatus, 0));
        if (pending != null && pending > 0) {
            throw BusinessException.conflict("你已举报过该评价，正在处理中");
        }
        Report report = new Report();
        report.setUserId(loginUser.id());
        report.setTargetType("REVIEW");
        report.setTargetId(id);
        report.setReason(reason);
        report.setStatus(0);
        reportMapper.insert(report);
    }

    /**
     * 全站最新已通过评价（首页「大家都在吃」实时评价流）。
     */
    public List<ReviewVO> feed(Integer limit) {
        int n = limit == null || limit < 1 ? 6 : Math.min(limit, 20);
        Page<Review> p = reviewMapper.selectPage(new Page<>(1, n), Wrappers.<Review>lambdaQuery()
                .eq(Review::getStatus, STATUS_APPROVED)
                .orderByDesc(Review::getCreateTime)
                .orderByDesc(Review::getId));
        LoginUser viewer = UserContext.get();
        return toVOList(p.getRecords(), viewer != null ? viewer.id() : null, false);
    }

    /**
     * 商家回复评价（一个评价一条回复，再次调用即修改回复）；只允许回复自己窗口下菜品的已通过评价。
     */
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO reply(Long id, String content) {
        LoginUser loginUser = UserContext.require();
        Review review = requireReview(id);
        if (review.getStatus() == null || review.getStatus() != STATUS_APPROVED) {
            throw BusinessException.of("只能回复已通过审核的评价");
        }
        Dish dish = dishMapper.selectById(review.getDishId());
        if (dish == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        Long owned = stallMapper.selectCount(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getId, dish.getStallId()).eq(Stall::getOwnerId, loginUser.id()));
        if (owned == null || owned == 0) {
            throw BusinessException.forbidden("无权回复该评价");
        }
        reviewMapper.update(null, Wrappers.<Review>lambdaUpdate()
                .eq(Review::getId, id)
                .set(Review::getReply, content)
                .set(Review::getReplyTime, LocalDateTime.now()));
        notificationService.push(review.getUserId(), NotificationService.TYPE_MERCHANT_REPLY,
                "商家回复了你的评价",
                "商家回复了你对「" + dish.getName() + "」的评价：" + content,
                "REVIEW", id, "/dish/" + dish.getId());
        return toVO(reviewMapper.selectById(id), null, true);
    }

    /**
     * 商家删除自己的回复。
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteReply(Long id) {
        LoginUser loginUser = UserContext.require();
        Review review = requireReview(id);
        Dish dish = dishMapper.selectById(review.getDishId());
        if (dish == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        Long owned = stallMapper.selectCount(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getId, dish.getStallId()).eq(Stall::getOwnerId, loginUser.id()));
        if (owned == null || owned == 0) {
            throw BusinessException.forbidden("无权操作该评价");
        }
        reviewMapper.update(null, Wrappers.<Review>lambdaUpdate()
                .eq(Review::getId, id)
                .set(Review::getReply, null)
                .set(Review::getReplyTime, null));
    }

    /**
     * 菜品详情页：已通过的评价分页，sort = latest（默认）或 likes。
     */
    public PageResult<ReviewVO> pageByDish(Long dishId, Integer page, Integer size, String sort) {
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        LambdaQueryWrapper<Review> wrapper = Wrappers.<Review>lambdaQuery()
                .eq(Review::getDishId, dishId)
                .eq(Review::getStatus, STATUS_APPROVED);
        if ("likes".equals(sort)) {
            wrapper.orderByDesc(Review::getLikeCount).orderByDesc(Review::getCreateTime);
        } else {
            wrapper.orderByDesc(Review::getCreateTime).orderByDesc(Review::getId);
        }
        Page<Review> p = reviewMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        LoginUser viewer = UserContext.get();
        return PageResult.of(toVOList(p.getRecords(), viewer != null ? viewer.id() : null, false),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 管理端：评价分页（可看全部状态），待审核排在前面。
     */
    public PageResult<ReviewVO> adminPage(Integer status, Long dishId, String keyword, Integer page, Integer size) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        LambdaQueryWrapper<Review> wrapper = Wrappers.<Review>lambdaQuery()
                .eq(status != null, Review::getStatus, status)
                .eq(dishId != null, Review::getDishId, dishId)
                .like(StringUtils.hasText(keyword), Review::getContent, keyword)
                .orderByAsc(Review::getStatus)
                .orderByDesc(Review::getCreateTime)
                .orderByDesc(Review::getId);
        Page<Review> p = reviewMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageResult.of(toVOList(p.getRecords(), null, true), p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 管理端审核：1 通过 / 2 拒绝，并同步重算菜品评分。
     */
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, ReviewAuditRequest req) {
        Review old = requireReview(id);
        Review update = new Review();
        update.setId(id);
        update.setStatus(req.status());
        update.setAuditRemark(req.auditRemark());
        update.setAuditTime(LocalDateTime.now());
        reviewMapper.updateById(update);
        // auditRemark 可能为 null，用 wrapper 显式写入
        reviewMapper.update(null, Wrappers.<Review>lambdaUpdate()
                .eq(Review::getId, id)
                .set(Review::getAuditRemark, req.auditRemark()));
        statsSyncService.syncDishReviewStats(old.getDishId());
        evictStatsCache();
        // 积分联动：审核通过发放评价奖励（带图加分、同一评价幂等）；驳回/隐藏则扣回已发放的奖励
        if (req.status() != null && req.status() == STATUS_APPROVED) {
            boolean hasImages = reviewImageMapper.selectCount(Wrappers.<ReviewImage>lambdaQuery()
                    .eq(ReviewImage::getReviewId, id)) > 0;
            pointsService.onReviewApproved(old, hasImages);
        } else {
            pointsService.onReviewRevoked(old.getUserId(), id);
        }
    }

    /**
     * 商家端：查看本店某菜品的评价（只读，已通过的评价）。
     */
    public PageResult<ReviewVO> pageByDishForMerchant(Long dishId, Integer page, Integer size) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        Page<Review> p = reviewMapper.selectPage(new Page<>(pageNo, pageSize), Wrappers.<Review>lambdaQuery()
                .eq(Review::getDishId, dishId)
                .eq(Review::getStatus, STATUS_APPROVED)
                .orderByDesc(Review::getCreateTime)
                .orderByDesc(Review::getId));
        return PageResult.of(toVOList(p.getRecords(), null, true), p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 隐藏评价（举报成立时由管理员调用），并同步重算菜品评分。
     */
    @Transactional(rollbackFor = Exception.class)
    public void hide(Long id, String remark) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            return;
        }
        reviewMapper.update(null, Wrappers.<Review>lambdaUpdate()
                .eq(Review::getId, id)
                .set(Review::getStatus, STATUS_HIDDEN)
                .set(Review::getAuditRemark, remark)
                .set(Review::getAuditTime, LocalDateTime.now()));
        statsSyncService.syncDishReviewStats(review.getDishId());
        evictStatsCache();
        // 评价被隐藏：扣回已发放的评价奖励与点赞奖励（幂等，未发放过则无操作）
        pointsService.onReviewRevoked(review.getUserId(), review.getId());
    }

    private void evictStatsCache() {
        cacheService.evict("stats:public");
        cacheService.evictPrefix("recommend:similar:");
    }

    public ReviewVO toVO(Review review, Long viewerId, boolean revealAnonymous) {
        return toVOList(List.of(review), viewerId, revealAnonymous).get(0);
    }

    /**
     * 批量组装 ReviewVO：补齐菜品名、用户昵称/头像、图片列表、当前用户是否已点赞。
     * 匿名评价对非本人隐藏昵称与头像（revealAnonymous=true 用于管理端）。
     */
    public List<ReviewVO> toVOList(List<Review> reviews, Long viewerId, boolean revealAnonymous) {
        if (reviews == null || reviews.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> reviewIds = reviews.stream().map(Review::getId).toList();
        List<Long> dishIds = reviews.stream().map(Review::getDishId).distinct().toList();
        List<Long> userIds = reviews.stream().map(Review::getUserId).distinct().toList();

        Map<Long, Dish> dishMap = dishIds.isEmpty() ? Map.of()
                : dishMapper.selectBatchIds(dishIds).stream()
                .collect(Collectors.toMap(Dish::getId, d -> d, (a, b) -> a));
        Map<Long, User> users = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        Map<Long, List<String>> imageMap = new HashMap<>();
        for (ReviewImage img : reviewImageMapper.selectList(Wrappers.<ReviewImage>lambdaQuery()
                .in(ReviewImage::getReviewId, reviewIds)
                .orderByAsc(ReviewImage::getSort).orderByAsc(ReviewImage::getId))) {
            imageMap.computeIfAbsent(img.getReviewId(), k -> new ArrayList<>()).add(img.getUrl());
        }

        Set<Long> likedIds = new HashSet<>();
        if (viewerId != null) {
            for (ReviewLike like : reviewLikeMapper.selectList(Wrappers.<ReviewLike>lambdaQuery()
                    .in(ReviewLike::getReviewId, reviewIds).eq(ReviewLike::getUserId, viewerId))) {
                likedIds.add(like.getReviewId());
            }
        }

        List<ReviewVO> result = new ArrayList<>(reviews.size());
        for (Review r : reviews) {
            boolean anonymous = r.getIsAnonymous() != null && r.getIsAnonymous() == 1;
            boolean self = viewerId != null && viewerId.equals(r.getUserId());
            boolean showAuthor = !anonymous || revealAnonymous || self;
            User u = users.get(r.getUserId());
            Dish dish = dishMap.get(r.getDishId());
            result.add(new ReviewVO(
                    r.getId(), r.getDishId(), dish != null ? dish.getName() : null,
                    showAuthor ? r.getUserId() : null,
                    showAuthor ? (u != null ? u.getNickname() : "未知用户") : "匿名同学",
                    showAuthor && u != null ? u.getAvatar() : null,
                    r.getScoreTaste(), r.getScorePrice(), r.getScoreHygiene(), r.getScoreOverall(),
                    r.getContent(), r.getIsAnonymous(), r.getLikeCount(),
                    viewerId != null && likedIds.contains(r.getId()),
                    r.getStatus(), r.getAuditRemark(), r.getAuditTime(),
                    imageMap.getOrDefault(r.getId(), List.of()), r.getCreateTime(),
                    r.getReply(), r.getReplyTime(),
                    dish != null ? dish.getCoverImg() : null,
                    dish != null ? dish.getPrice() : null
            ));
        }
        return result;
    }

    private Review requireReview(Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评价不存在");
        }
        return review;
    }

    private BigDecimal calcOverall(int taste, int price, int hygiene) {
        return BigDecimal.valueOf(taste).multiply(new BigDecimal("0.5"))
                .add(BigDecimal.valueOf(price).multiply(new BigDecimal("0.3")))
                .add(BigDecimal.valueOf(hygiene).multiply(new BigDecimal("0.2")))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private void validateImages(List<String> images) {
        if (images == null) {
            return;
        }
        for (String url : images) {
            if (!StringUtils.hasText(url) || url.length() > 255) {
                throw BusinessException.of("图片地址不合法");
            }
        }
    }

    private void saveImages(Long reviewId, List<String> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        int sort = 0;
        for (String url : images) {
            ReviewImage img = new ReviewImage();
            img.setReviewId(reviewId);
            img.setUrl(url);
            img.setSort(sort++);
            reviewImageMapper.insert(img);
        }
    }
}