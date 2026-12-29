package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.BusinessException;
import com.campus.dish.common.PageResult;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.DishQuery;
import com.campus.dish.dto.ReportHandleRequest;
import com.campus.dish.dto.ReportVO;
import com.campus.dish.dto.ReviewAuditRequest;
import com.campus.dish.dto.ReviewVO;
import com.campus.dish.dto.UserVO;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.Report;
import com.campus.dish.entity.Review;
import com.campus.dish.entity.User;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.ReportMapper;
import com.campus.dish.mapper.ReviewMapper;
import com.campus.dish.mapper.UserMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 管理端：用户、菜品上下架、评价审核、举报处理（食堂 / 窗口 / 公告的 CRUD 在各自 Service）。
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserMapper userMapper;
    private final DishMapper dishMapper;
    private final ReviewMapper reviewMapper;
    private final ReportMapper reportMapper;
    private final DishService dishService;
    private final ReviewService reviewService;
    private final NotificationService notificationService;
    private final WorkOrderService workOrderService;
    private final CacheService cacheService;
    private final PointsService pointsService;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    // ---------------------------- 用户 ----------------------------

    public PageResult<UserVO> users(String keyword, String role, Integer status, Integer page, Integer size) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        Page<User> p = userMapper.selectPage(new Page<>(pageNo, pageSize), Wrappers.<User>lambdaQuery()
                .and(StringUtils.hasText(keyword), w -> w.like(User::getUsername, keyword).or().like(User::getNickname, keyword))
                .eq(StringUtils.hasText(role), User::getRole, role)
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getCreateTime)
                .orderByDesc(User::getId));
        return PageResult.of(p.getRecords().stream().map(UserVO::from).toList(),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateUserStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        LoginUser me = UserContext.require();
        if (id.equals(me.id())) {
            throw BusinessException.of("不能修改自己的账号状态");
        }
        if ("ADMIN".equals(user.getRole()) && status == 0) {
            throw BusinessException.of("不能禁用管理员账号");
        }
        User update = new User();
        update.setId(id);
        update.setStatus(status);
        userMapper.updateById(update);
    }

    /**
     * 管理员重置用户密码为默认密码 123456（不能重置自己的密码）。
     */
    @Transactional(rollbackFor = Exception.class)
    public String resetPassword(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        LoginUser me = UserContext.require();
        if (id.equals(me.id())) {
            throw BusinessException.of("不能在此重置自己的密码");
        }
        String defaultPassword = "123456";
        User update = new User();
        update.setId(id);
        update.setPassword(passwordEncoder.encode(defaultPassword));
        userMapper.updateById(update);
        return defaultPassword;
    }

    // ---------------------------- 菜品 ----------------------------

    public PageResult<DishListVO> dishes(DishQuery query) {
        return dishService.pageForAdmin(query);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateDishStatus(Long id, Integer status) {
        Dish dish = dishMapper.selectById(id);
        if (dish == null) {
            throw BusinessException.notFound("菜品不存在");
        }
        Dish update = new Dish();
        update.setId(id);
        update.setStatus(status);
        dishMapper.updateById(update);
        cacheService.evict("stats:public");
        cacheService.evictPrefix("recommend:similar:");
    }

    // ---------------------------- 评价审核 ----------------------------

    public PageResult<ReviewVO> reviews(Integer status, Long dishId, String keyword, Integer page, Integer size) {
        return reviewService.adminPage(status, dishId, keyword, page, size);
    }

    @Transactional(rollbackFor = Exception.class)
    public void auditReview(Long id, ReviewAuditRequest req) {
        reviewService.audit(id, req);
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            return;
        }
        Dish dish = dishMapper.selectById(review.getDishId());
        String dishName = dish != null ? dish.getName() : "菜品";
        boolean approved = req.status() != null && req.status() == ReviewService.STATUS_APPROVED;
        String remark = StringUtils.hasText(req.auditRemark()) ? "，审核备注：" + req.auditRemark() : "";
        notificationService.push(review.getUserId(), NotificationService.TYPE_REVIEW_AUDIT,
                approved ? "你的评价已通过审核" : "你的评价未通过审核",
                "你对「" + dishName + "」的评价" + (approved ? "已通过审核并计入菜品评分" : "未通过审核") + remark,
                "REVIEW", review.getId(), "/me");
        if (approved) {
            // 评价通过后按规则引擎评估是否自动生成食安/整改工单（同一评价只会生成一次）
            workOrderService.onReviewAudited(review);
        }
    }

    // ---------------------------- 举报处理 ----------------------------

    public PageResult<ReportVO> reports(Integer status, Integer page, Integer size) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        Page<Report> p = reportMapper.selectPage(new Page<>(pageNo, pageSize), Wrappers.<Report>lambdaQuery()
                .eq(status != null, Report::getStatus, status)
                .orderByAsc(Report::getStatus)
                .orderByDesc(Report::getCreateTime)
                .orderByDesc(Report::getId));
        List<Report> records = p.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), p.getTotal(), p.getCurrent(), p.getSize());
        }

        List<Long> reporterIds = records.stream().map(Report::getUserId).distinct().toList();
        Map<Long, String> reporterNames = userMapper.selectBatchIds(reporterIds).stream()
                .collect(Collectors.toMap(User::getId, User::getNickname, (a, b) -> a));

        List<Long> reviewTargetIds = records.stream()
                .filter(r -> "REVIEW".equals(r.getTargetType())).map(Report::getTargetId).distinct().toList();
        Map<Long, String> reviewSummary = new HashMap<>();
        if (!reviewTargetIds.isEmpty()) {
            List<Review> reviews = reviewMapper.selectBatchIds(reviewTargetIds);
            List<Long> dishIds = reviews.stream().map(Review::getDishId).distinct().toList();
            Map<Long, String> dishNames = dishIds.isEmpty() ? Map.of()
                    : dishMapper.selectBatchIds(dishIds).stream()
                    .collect(Collectors.toMap(Dish::getId, Dish::getName, (a, b) -> a));
            for (Review r : reviews) {
                String content = r.getContent() == null ? "" : r.getContent();
                if (content.length() > 40) {
                    content = content.substring(0, 40) + "…";
                }
                reviewSummary.put(r.getId(), "评价#" + r.getId() + "「" + dishNames.getOrDefault(r.getDishId(), "未知菜品") + "」：" + content);
            }
        }

        List<ReportVO> list = new ArrayList<>();
        for (Report r : records) {
            list.add(new ReportVO(r.getId(), r.getUserId(), reporterNames.get(r.getUserId()),
                    r.getTargetType(), r.getTargetId(), summarize(r, reviewSummary),
                    r.getReason(), r.getStatus(), r.getHandleRemark(), r.getCreateTime(), r.getUpdateTime()));
        }
        return PageResult.of(list, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /**
     * 处理举报：status=1 成立（评价类举报会隐藏对应评价并重算评分），status=2 驳回。
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleReport(Long id, ReportHandleRequest req) {
        Report report = reportMapper.selectById(id);
        if (report == null) {
            throw BusinessException.notFound("举报不存在");
        }
        if (report.getStatus() == null || report.getStatus() != 0) {
            throw BusinessException.of("该举报已处理，请勿重复操作");
        }
        reportMapper.update(null, Wrappers.<Report>lambdaUpdate()
                .eq(Report::getId, id)
                .set(Report::getStatus, req.status())
                .set(Report::getHandleRemark, req.handleRemark())
                .set(Report::getUpdateTime, LocalDateTime.now()));
        if (req.status() == 1 && "REVIEW".equals(report.getTargetType())) {
            String remark = "举报成立：" + (StringUtils.hasText(req.handleRemark()) ? req.handleRemark() : report.getReason());
            reviewService.hide(report.getTargetId(), remark);
        }
        boolean accepted = req.status() != null && req.status() == 1;
        if (accepted) {
            // 举报成立：给举报人发放积分奖励（同一举报幂等）
            pointsService.onReportAccepted(report);
        }
        String handleRemark = StringUtils.hasText(req.handleRemark()) ? "，处理说明：" + req.handleRemark() : "";
        notificationService.push(report.getUserId(), NotificationService.TYPE_REPORT,
                accepted ? "你的举报已处理" : "你的举报已驳回",
                "你提交的举报（" + report.getReason() + "）" + (accepted ? "经核实成立，已处理" : "经核实不成立，已驳回") + handleRemark,
                "REPORT", report.getId(), "/notifications");
    }

    private String summarize(Report r, Map<Long, String> reviewSummary) {
        if ("REVIEW".equals(r.getTargetType())) {
            return reviewSummary.getOrDefault(r.getTargetId(), "评价#" + r.getTargetId());
        }
        if ("DISH".equals(r.getTargetType())) {
            Dish d = dishMapper.selectById(r.getTargetId());
            return d == null ? "菜品#" + r.getTargetId() : "菜品「" + d.getName() + "」";
        }
        if ("USER".equals(r.getTargetType())) {
            User u = userMapper.selectById(r.getTargetId());
            return u == null ? "用户#" + r.getTargetId() : "用户「" + u.getNickname() + "」";
        }
        return r.getTargetType() + "#" + r.getTargetId();
    }
}