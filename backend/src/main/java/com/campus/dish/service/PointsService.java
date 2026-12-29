package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.BusinessException;
import com.campus.dish.common.PageResult;
import com.campus.dish.dto.PointLedgerVO;
import com.campus.dish.dto.PointRedeemRequest;
import com.campus.dish.dto.PointRedemptionVO;
import com.campus.dish.dto.PointRewardVO;
import com.campus.dish.dto.PointRuleVO;
import com.campus.dish.dto.PointsLeaderboardVO;
import com.campus.dish.dto.PointsSummaryVO;
import com.campus.dish.entity.PointLedger;
import com.campus.dish.entity.PointRedemption;
import com.campus.dish.entity.PointReward;
import com.campus.dish.entity.Review;
import com.campus.dish.entity.ReviewLike;
import com.campus.dish.entity.User;
import com.campus.dish.entity.UserPoints;
import com.campus.dish.entity.Report;
import com.campus.dish.mapper.PointLedgerMapper;
import com.campus.dish.mapper.PointRedemptionMapper;
import com.campus.dish.mapper.PointRewardMapper;
import com.campus.dish.mapper.ReviewLikeMapper;
import com.campus.dish.mapper.UserMapper;
import com.campus.dish.mapper.UserPointsMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 美食积分体系：
 * <ul>
 *   <li>赚取：评价通过审核 +10（带图 +5）；评价每获 1 个赞 +2（每日靠点赞最多 +20）；举报成立 +20</li>
 *   <li>扣回：取消点赞扣回该赞奖励；评价被删除/隐藏/驳回扣回该评价的评价奖励与全部点赞奖励</li>
 *   <li>幂等：point_ledger 的 (user_id, biz_type, biz_id) 唯一，同一业务事件只会入账一次</li>
 *   <li>消耗：积分商城兑换权益（行锁扣减余额 + 有限库存原子扣减 + 生成兑换码）</li>
 *   <li>等级：按累计获得积分（total_earned）计算 Lv1~Lv5</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class PointsService {

    public static final int POINTS_REVIEW_APPROVED = 10;
    public static final int POINTS_REVIEW_IMAGE = 5;
    public static final int POINTS_REVIEW_LIKE = 2;
    public static final int POINTS_REPORT_ACCEPTED = 20;

    /** 每日靠「评价获赞」最多获得的积分（10 个赞） */
    public static final int REVIEW_LIKE_DAILY_CAP = 20;

    public static final String BIZ_REVIEW_APPROVED = "REVIEW_APPROVED";
    public static final String BIZ_REVIEW_LIKE = "REVIEW_LIKE";
    public static final String BIZ_REVIEW_LIKE_CANCEL = "REVIEW_LIKE_CANCEL";
    public static final String BIZ_REVIEW_REVOKED = "REVIEW_REVOKED";
    public static final String BIZ_LIKE_REVOKED = "LIKE_REVOKED";
    public static final String BIZ_REPORT_ACCEPTED = "REPORT_ACCEPTED";
    public static final String BIZ_REDEEM = "REDEEM";

    private static final int[] LEVEL_MIN = {0, 100, 300, 700, 1500};
    private static final String[] LEVEL_NAMES = {"新手食客", "校园吃货", "美食达人", "食堂侦探", "食光传奇"};

    private static final Map<String, String> BIZ_TYPE_NAMES = Map.of(
            BIZ_REVIEW_APPROVED, "评价奖励",
            BIZ_REVIEW_LIKE, "获赞奖励",
            BIZ_REVIEW_LIKE_CANCEL, "取消点赞扣回",
            BIZ_REVIEW_REVOKED, "评价奖励扣回",
            BIZ_LIKE_REVOKED, "点赞奖励扣回",
            BIZ_REPORT_ACCEPTED, "举报奖励",
            BIZ_REDEEM, "积分兑换"
    );

    private static final char[] CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserPointsMapper userPointsMapper;
    private final PointLedgerMapper pointLedgerMapper;
    private final PointRewardMapper pointRewardMapper;
    private final PointRedemptionMapper pointRedemptionMapper;
    private final ReviewLikeMapper reviewLikeMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    // ------------------------------------------------------------------
    // 业务事件入口（由 ReviewService / AdminService 在对应业务事务内调用）
    // ------------------------------------------------------------------

    /**
     * 评价审核通过：发放评价奖励（+10，带图再 +5）。同一评价只发一次。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean onReviewApproved(Review review, boolean hasImages) {
        if (review == null || review.getId() == null || review.getUserId() == null) {
            return false;
        }
        int amount = POINTS_REVIEW_APPROVED + (hasImages ? POINTS_REVIEW_IMAGE : 0);
        String desc = hasImages ? "评价通过审核奖励（含图）" : "评价通过审核奖励";
        return grant(review.getUserId(), BIZ_REVIEW_APPROVED, review.getId(), amount, desc);
    }

    /**
     * 评价被点赞：给评价作者发放获赞奖励（+2），自赞不计分，且受每日点赞积分上限约束。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean onReviewLike(Review review, ReviewLike like) {
        if (review == null || like == null || like.getId() == null || review.getUserId() == null) {
            return false;
        }
        if (Objects.equals(review.getUserId(), like.getUserId())) {
            return false; // 自己点赞自己的评价不计分
        }
        Long authorId = review.getUserId();
        int todayEarned = todayLikePoints(authorId);
        if (todayEarned + POINTS_REVIEW_LIKE > REVIEW_LIKE_DAILY_CAP) {
            return false; // 今日点赞奖励已达上限
        }
        return grant(authorId, BIZ_REVIEW_LIKE, like.getId(), POINTS_REVIEW_LIKE, "评价获得点赞奖励");
    }

    /**
     * 取消点赞：若该赞曾为作者发放过积分，则等额扣回。
     */
    @Transactional(rollbackFor = Exception.class)
    public int onReviewUnlike(Long authorId, Long likeId) {
        if (authorId == null || likeId == null) {
            return 0;
        }
        PointLedger likeLedger = findLedger(authorId, BIZ_REVIEW_LIKE, likeId);
        if (likeLedger == null) {
            return 0; // 自赞或超出每日上限时没有发过积分，无需扣回
        }
        return deduct(authorId, BIZ_REVIEW_LIKE_CANCEL, likeId, likeLedger.getChangeAmount(),
                "评价被取消点赞，扣回奖励");
    }

    /**
     * 评价被删除 / 隐藏 / 驳回：扣回该评价的评价奖励，以及仍然有效的点赞奖励。
     * 调用方需保证在删除评价（级联删除 review_like）之前调用。
     */
    @Transactional(rollbackFor = Exception.class)
    public void onReviewRevoked(Long authorId, Long reviewId) {
        if (authorId == null || reviewId == null) {
            return;
        }
        PointLedger approval = findLedger(authorId, BIZ_REVIEW_APPROVED, reviewId);
        if (approval != null) {
            deduct(authorId, BIZ_REVIEW_REVOKED, reviewId, approval.getChangeAmount(),
                    "评价被删除/隐藏/驳回，扣回评价奖励");
        }
        List<ReviewLike> likes = reviewLikeMapper.selectList(Wrappers.<ReviewLike>lambdaQuery()
                .eq(ReviewLike::getReviewId, reviewId));
        for (ReviewLike like : likes) {
            if (Objects.equals(like.getUserId(), authorId)) {
                continue;
            }
            PointLedger likeLedger = findLedger(authorId, BIZ_REVIEW_LIKE, like.getId());
            if (likeLedger == null) {
                continue;
            }
            deduct(authorId, BIZ_LIKE_REVOKED, like.getId(), likeLedger.getChangeAmount(),
                    "评价被删除/隐藏/驳回，扣回点赞奖励");
        }
    }

    /**
     * 举报经核实成立：给举报人发放奖励（+20）。同一举报只发一次。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean onReportAccepted(Report report) {
        if (report == null || report.getId() == null || report.getUserId() == null) {
            return false;
        }
        return grant(report.getUserId(), BIZ_REPORT_ACCEPTED, report.getId(), POINTS_REPORT_ACCEPTED, "举报经核实成立奖励");
    }

    // ------------------------------------------------------------------
    // 账户与流水核心
    // ------------------------------------------------------------------

    /** 取用户积分账户，不存在则初始化一条 0 分账户（并发冲突时回读） */
    public UserPoints getOrCreate(Long userId) {
        UserPoints account = userPointsMapper.selectById(userId);
        if (account != null) {
            return account;
        }
        UserPoints init = new UserPoints();
        init.setUserId(userId);
        init.setBalance(0);
        init.setTotalEarned(0);
        init.setTotalSpent(0);
        try {
            userPointsMapper.insert(init);
        } catch (DuplicateKeyException ignore) {
            // 并发首次创建，忽略并回读
        }
        return userPointsMapper.selectById(userId);
    }

    /**
     * 发放积分：同一 (userId, bizType, bizId) 幂等，返回本次是否真正入账。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean grant(Long userId, String bizType, Long bizId, int amount, String description) {
        if (userId == null || bizId == null || amount <= 0) {
            return false;
        }
        getOrCreate(userId);
        UserPoints account = userPointsMapper.selectForUpdate(userId);
        if (account == null || existsLedger(userId, bizType, bizId)) {
            return false;
        }
        int balance = nvl(account.getBalance()) + amount;
        int totalEarned = nvl(account.getTotalEarned()) + amount;
        saveAccount(userId, balance, totalEarned, nvl(account.getTotalSpent()));
        insertLedger(userId, bizType, bizId, amount, balance, description);
        return true;
    }

    /**
     * 扣回积分：余额不足时最多扣到 0，流水记录实际扣减值；同一 (userId, bizType, bizId) 幂等。
     *
     * @return 实际扣减的积分数
     */
    @Transactional(rollbackFor = Exception.class)
    public int deduct(Long userId, String bizType, Long bizId, int amount, String description) {
        if (userId == null || bizId == null || amount <= 0) {
            return 0;
        }
        getOrCreate(userId);
        UserPoints account = userPointsMapper.selectForUpdate(userId);
        if (account == null || existsLedger(userId, bizType, bizId)) {
            return 0;
        }
        int balance = nvl(account.getBalance());
        int actual = Math.min(balance, amount);
        int newBalance = balance - actual;
        int newEarned = Math.max(0, nvl(account.getTotalEarned()) - actual);
        saveAccount(userId, newBalance, newEarned, nvl(account.getTotalSpent()));
        String desc = actual < amount
                ? description + "（余额不足，实际扣减 " + actual + " 分）"
                : description;
        insertLedger(userId, bizType, bizId, -actual, newBalance, desc);
        return actual;
    }

    /** 当日已通过「评价获赞」获得的积分 */
    public int todayLikePoints(Long userId) {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        Integer sum = pointLedgerMapper.sumSince(userId, BIZ_REVIEW_LIKE, start);
        return sum == null ? 0 : sum;
    }

    // ------------------------------------------------------------------
    // 查询接口
    // ------------------------------------------------------------------

    public PointsSummaryVO summary() {
        LoginUser user = UserContext.require();
        UserPoints account = getOrCreate(user.id());
        int totalEarned = nvl(account.getTotalEarned());
        LevelInfo level = levelOf(totalEarned);
        return new PointsSummaryVO(
                nvl(account.getBalance()),
                totalEarned,
                nvl(account.getTotalSpent()),
                level.level(),
                level.name(),
                level.nextLevelName(),
                level.nextLevelAt(),
                level.progress()
        );
    }

    public PageResult<PointLedgerVO> ledger(Integer page, Integer size, String bizType) {
        LoginUser user = UserContext.require();
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        Page<PointLedger> p = pointLedgerMapper.selectPage(new Page<>(pageNo, pageSize),
                Wrappers.<PointLedger>lambdaQuery()
                        .eq(PointLedger::getUserId, user.id())
                        .eq(StringUtils.hasText(bizType), PointLedger::getBizType, bizType)
                        .orderByDesc(PointLedger::getCreateTime)
                        .orderByDesc(PointLedger::getId));
        List<PointLedgerVO> records = new ArrayList<>(p.getRecords().size());
        for (PointLedger l : p.getRecords()) {
            records.add(new PointLedgerVO(l.getId(), l.getBizType(),
                    BIZ_TYPE_NAMES.getOrDefault(l.getBizType(), l.getBizType()),
                    l.getChangeAmount(), l.getBalanceAfter(), l.getDescription(), l.getCreateTime()));
        }
        return PageResult.of(records, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public List<PointRuleVO> rules() {
        return List.of(
                new PointRuleVO(BIZ_REVIEW_APPROVED, "发表评价并通过审核",
                        "评价经管理员审核通过后发放，带图评价额外加分；同一评价只发放一次", "+" + POINTS_REVIEW_APPROVED + "（带图再 +" + POINTS_REVIEW_IMAGE + "）"),
                new PointRuleVO(BIZ_REVIEW_LIKE, "评价获得点赞",
                        "你的评价被其他同学点赞即可得分，取消点赞会扣回；每日点赞奖励上限 " + REVIEW_LIKE_DAILY_CAP + " 分，自赞不计分", "+" + POINTS_REVIEW_LIKE + " / 赞"),
                new PointRuleVO(BIZ_REPORT_ACCEPTED, "举报评价被采纳",
                        "你举报的评价经管理员核实成立后发放", "+" + POINTS_REPORT_ACCEPTED),
                new PointRuleVO("REVOKE", "评价被删除 / 隐藏 / 驳回",
                        "已发放的评价奖励与点赞奖励将被扣回", "扣回对应积分"),
                new PointRuleVO(BIZ_REDEEM, "积分商城兑换",
                        "可用积分可在积分商城兑换早餐券、加菜券、代金券与专属徽章", "消耗积分")
        );
    }

    /** 积分商城权益列表；登录后返回当前余额是否足够兑换 */
    public List<PointRewardVO> rewards() {
        LoginUser user = UserContext.get();
        int balance = user != null ? nvl(getOrCreate(user.id()).getBalance()) : 0;
        List<PointReward> rewards = pointRewardMapper.selectList(Wrappers.<PointReward>lambdaQuery()
                .eq(PointReward::getStatus, 1)
                .orderByAsc(PointReward::getSort)
                .orderByAsc(PointReward::getId));
        List<PointRewardVO> result = new ArrayList<>(rewards.size());
        for (PointReward r : rewards) {
            boolean affordable = user != null && r.getCostPoints() != null && balance >= r.getCostPoints();
            result.add(new PointRewardVO(r.getId(), r.getName(), r.getDescription(), r.getCostPoints(),
                    r.getRewardType(), r.getStock(), affordable));
        }
        return result;
    }

    /**
     * 积分兑换：行锁校验余额 → 有限库存原子扣减 → 生成兑换记录与兑换码 → 扣分流水 → 站内通知。
     */
    @Transactional(rollbackFor = Exception.class)
    public PointRedemptionVO redeem(PointRedeemRequest req) {
        LoginUser user = UserContext.require();
        PointReward reward = pointRewardMapper.selectById(req.rewardId());
        if (reward == null || reward.getStatus() == null || reward.getStatus() != 1) {
            throw BusinessException.notFound("兑换权益不存在或已下架");
        }
        int cost = reward.getCostPoints() == null ? 0 : reward.getCostPoints();
        if (cost <= 0) {
            throw BusinessException.of("该权益暂不可兑换");
        }
        getOrCreate(user.id());
        UserPoints account = userPointsMapper.selectForUpdate(user.id());
        if (account == null) {
            throw BusinessException.of("积分账户异常，请稍后重试");
        }
        int balance = nvl(account.getBalance());
        if (balance < cost) {
            throw BusinessException.of("积分不足：当前可用 " + balance + " 分，兑换该权益需要 " + cost + " 分");
        }
        if (reward.getStock() != null && reward.getStock() >= 0) {
            if (pointRewardMapper.decreaseStock(reward.getId()) == 0) {
                throw BusinessException.of("该权益已被兑完，看看其他权益吧");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        PointRedemption redemption = new PointRedemption();
        redemption.setUserId(user.id());
        redemption.setRewardId(reward.getId());
        redemption.setRewardName(reward.getName());
        redemption.setCostPoints(cost);
        redemption.setRedeemCode(generateRedeemCode());
        redemption.setStatus(0);
        redemption.setCreateTime(now);
        pointRedemptionMapper.insert(redemption);

        int newBalance = balance - cost;
        saveAccount(user.id(), newBalance, nvl(account.getTotalEarned()), nvl(account.getTotalSpent()) + cost);
        insertLedger(user.id(), BIZ_REDEEM, redemption.getId(), -cost, newBalance, "兑换「" + reward.getName() + "」");

        notificationService.push(user.id(), NotificationService.TYPE_SYSTEM, "积分兑换成功",
                "你使用 " + cost + " 积分兑换了「" + reward.getName() + "」，兑换码：" + redemption.getRedeemCode()
                        + "，请凭码到食堂服务台核销。有效期与使用规则见积分商城说明。",
                "POINTS", redemption.getId(), "/me?tab=points");
        return toRedemptionVO(redemption);
    }

    public PageResult<PointRedemptionVO> redemptions(Integer page, Integer size) {
        LoginUser user = UserContext.require();
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        Page<PointRedemption> p = pointRedemptionMapper.selectPage(new Page<>(pageNo, pageSize),
                Wrappers.<PointRedemption>lambdaQuery()
                        .eq(PointRedemption::getUserId, user.id())
                        .orderByDesc(PointRedemption::getCreateTime)
                        .orderByDesc(PointRedemption::getId));
        List<PointRedemptionVO> records = p.getRecords().stream().map(this::toRedemptionVO).toList();
        return PageResult.of(records, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 美食达人榜：按累计获得积分降序，只展示昵称与头像 */
    public List<PointsLeaderboardVO> leaderboard(Integer limit) {
        int n = limit == null || limit < 1 ? 10 : Math.min(limit, 50);
        List<UserPoints> top = userPointsMapper.selectList(Wrappers.<UserPoints>lambdaQuery()
                .gt(UserPoints::getTotalEarned, 0)
                .orderByDesc(UserPoints::getTotalEarned)
                .orderByAsc(UserPoints::getUserId)
                .last("LIMIT " + n));
        if (top.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = top.stream().map(UserPoints::getUserId).toList();
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        LoginUser me = UserContext.get();
        List<PointsLeaderboardVO> result = new ArrayList<>(top.size());
        int rank = 1;
        for (UserPoints up : top) {
            User u = userMap.get(up.getUserId());
            int earned = nvl(up.getTotalEarned());
            LevelInfo level = levelOf(earned);
            result.add(new PointsLeaderboardVO(rank++, u != null ? u.getNickname() : "校园同学",
                    u != null ? u.getAvatar() : null, earned, level.level(), level.name(),
                    me != null && Objects.equals(me.id(), up.getUserId())));
        }
        return result;
    }

    // ------------------------------------------------------------------
    // 等级与内部工具
    // ------------------------------------------------------------------

    public record LevelInfo(int level, String name, Integer nextLevelAt, String nextLevelName, int progress) {
    }

    /**
     * 按累计获得积分计算等级：Lv1 0-99 新手食客 / Lv2 100-299 校园吃货 / Lv3 300-699 美食达人 /
     * Lv4 700-1499 食堂侦探 / Lv5 1500+ 食光传奇。progress 为当前等级到下一等级的进度（0-100）。
     */
    public static LevelInfo levelOf(int totalEarned) {
        int earned = Math.max(0, totalEarned);
        int idx = 0;
        for (int i = 0; i < LEVEL_MIN.length; i++) {
            if (earned >= LEVEL_MIN[i]) {
                idx = i;
            }
        }
        boolean hasNext = idx + 1 < LEVEL_MIN.length;
        Integer nextAt = hasNext ? LEVEL_MIN[idx + 1] : null;
        String nextName = hasNext ? LEVEL_NAMES[idx + 1] : null;
        int progress;
        if (!hasNext) {
            progress = 100;
        } else {
            int span = LEVEL_MIN[idx + 1] - LEVEL_MIN[idx];
            progress = span <= 0 ? 100 : (int) Math.round((earned - LEVEL_MIN[idx]) * 100.0 / span);
            progress = Math.max(0, Math.min(100, progress));
        }
        return new LevelInfo(idx + 1, LEVEL_NAMES[idx], nextAt, nextName, progress);
    }

    private boolean existsLedger(Long userId, String bizType, Long bizId) {
        Long count = pointLedgerMapper.selectCount(Wrappers.<PointLedger>lambdaQuery()
                .eq(PointLedger::getUserId, userId)
                .eq(PointLedger::getBizType, bizType)
                .eq(PointLedger::getBizId, bizId));
        return count != null && count > 0;
    }

    private PointLedger findLedger(Long userId, String bizType, Long bizId) {
        return pointLedgerMapper.selectOne(Wrappers.<PointLedger>lambdaQuery()
                .eq(PointLedger::getUserId, userId)
                .eq(PointLedger::getBizType, bizType)
                .eq(PointLedger::getBizId, bizId)
                .last("LIMIT 1"));
    }

    private void saveAccount(Long userId, int balance, int totalEarned, int totalSpent) {
        UserPoints update = new UserPoints();
        update.setUserId(userId);
        update.setBalance(balance);
        update.setTotalEarned(totalEarned);
        update.setTotalSpent(totalSpent);
        userPointsMapper.updateById(update);
    }

    private void insertLedger(Long userId, String bizType, Long bizId, int changeAmount,
                              int balanceAfter, String description) {
        PointLedger ledger = new PointLedger();
        ledger.setUserId(userId);
        ledger.setBizType(bizType);
        ledger.setBizId(bizId);
        ledger.setChangeAmount(changeAmount);
        ledger.setBalanceAfter(balanceAfter);
        ledger.setDescription(description == null ? null : (description.length() > 200 ? description.substring(0, 200) : description));
        ledger.setCreateTime(LocalDateTime.now());
        pointLedgerMapper.insert(ledger);
    }

    private String generateRedeemCode() {
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder sb = new StringBuilder("SG");
            for (int i = 0; i < 10; i++) {
                sb.append(CODE_CHARS[RANDOM.nextInt(CODE_CHARS.length)]);
            }
            String code = sb.toString();
            Long count = pointRedemptionMapper.selectCount(Wrappers.<PointRedemption>lambdaQuery()
                    .eq(PointRedemption::getRedeemCode, code));
            if (count == null || count == 0) {
                return code;
            }
        }
        throw BusinessException.of("兑换码生成失败，请稍后重试");
    }

    private PointRedemptionVO toRedemptionVO(PointRedemption r) {
        return new PointRedemptionVO(r.getId(), r.getRewardName(), r.getCostPoints(), r.getRedeemCode(),
                r.getStatus(), r.getCreateTime(), r.getUsedTime());
    }

    private static int nvl(Integer v) {
        return v == null ? 0 : v;
    }
}