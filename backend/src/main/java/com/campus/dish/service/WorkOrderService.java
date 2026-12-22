package com.campus.dish.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.BusinessException;
import com.campus.dish.common.PageResult;
import com.campus.dish.dto.WorkOrderConfirmRequest;
import com.campus.dish.dto.WorkOrderCreateRequest;
import com.campus.dish.dto.WorkOrderDetailVO;
import com.campus.dish.dto.WorkOrderLogVO;
import com.campus.dish.dto.WorkOrderRectifyRequest;
import com.campus.dish.dto.WorkOrderStatsVO;
import com.campus.dish.dto.WorkOrderVO;
import com.campus.dish.entity.Canteen;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.Review;
import com.campus.dish.entity.Stall;
import com.campus.dish.entity.User;
import com.campus.dish.entity.WorkOrder;
import com.campus.dish.entity.WorkOrderLog;
import com.campus.dish.mapper.CanteenMapper;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.StallMapper;
import com.campus.dish.mapper.UserMapper;
import com.campus.dish.mapper.WorkOrderLogMapper;
import com.campus.dish.mapper.WorkOrderMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 食安/整改工单：自动触发（评价审核通过）、状态机流转、数据权限过滤、超时升级、通知联动。
 */
@Service
@RequiredArgsConstructor
public class WorkOrderService {

    private static final Logger log = LoggerFactory.getLogger(WorkOrderService.class);
    private static final Set<String> TYPES = Set.of("FOOD_SAFETY", "HYGIENE", "QUALITY", "SERVICE", "RECTIFY");
    private static final Set<String> SEVERITIES = Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");
    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderLogMapper logMapper;
    private final DishMapper dishMapper;
    private final StallMapper stallMapper;
    private final CanteenMapper canteenMapper;
    private final UserMapper userMapper;
    private final DataScopeService dataScopeService;
    private final NotificationService notificationService;

    // ------------------------------------------------------------------
    // 自动触发：评价审核通过后由 AdminService 调用
    // ------------------------------------------------------------------

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO onReviewAudited(Review review) {
        if (review == null || review.getStatus() == null || review.getStatus() != ReviewService.STATUS_APPROVED) {
            return null;
        }
        Long exists = workOrderMapper.selectCount(Wrappers.<WorkOrder>lambdaQuery()
                .eq(WorkOrder::getSource, "REVIEW").eq(WorkOrder::getSourceId, review.getId()));
        if (exists != null && exists > 0) {
            return null;
        }
        WorkOrderRuleEngine.Trigger trigger = WorkOrderRuleEngine.evaluate(review);
        if (trigger == null) {
            return null;
        }
        Dish dish = dishMapper.selectById(review.getDishId());
        if (dish == null) {
            return null;
        }
        Stall stall = dish.getStallId() == null ? null : stallMapper.selectById(dish.getStallId());
        Long canteenId = dish.getCanteenId() != null ? dish.getCanteenId() : (stall != null ? stall.getCanteenId() : null);
        if (canteenId == null) {
            return null;
        }
        String title = trigger.title() + " · " + dish.getName();
        String desc = "评价 #" + review.getId() + "（综合分 " + review.getScoreOverall() + "）："
                + (StringUtils.hasText(review.getContent()) ? review.getContent() : "用户未填写文字评价");
        WorkOrder order = createInternal(title, trigger.type(), "REVIEW", review.getId(), canteenId,
                dish.getStallId(), dish.getId(), desc, trigger.severity(), deadlineOf(trigger.severity()), null, null, "系统规则引擎");
        notifyCreated(order);
        return toVOList(List.of(workOrderMapper.selectById(order.getId()))).get(0);
    }

    // ------------------------------------------------------------------
    // 查询
    // ------------------------------------------------------------------

    public PageResult<WorkOrderVO> page(String status, String type, String severity, String keyword,
                                        Boolean overdueOnly, Integer page, Integer size) {
        DataScopeService.DataScope scope = dataScopeService.current();
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        LambdaQueryWrapper<WorkOrder> wrapper = Wrappers.<WorkOrder>lambdaQuery();
        applyScope(wrapper, scope);
        wrapper.eq(StringUtils.hasText(status), WorkOrder::getStatus, status)
                .eq(StringUtils.hasText(type), WorkOrder::getType, type)
                .eq(StringUtils.hasText(severity), WorkOrder::getSeverity, severity)
                .and(StringUtils.hasText(keyword), w -> w.like(WorkOrder::getTitle, keyword)
                        .or().like(WorkOrder::getOrderNo, keyword)
                        .or().like(WorkOrder::getDescription, keyword))
                .orderByDesc(WorkOrder::getCreateTime)
                .orderByDesc(WorkOrder::getId);
        Page<WorkOrder> p = workOrderMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<WorkOrderVO> vos = toVOList(p.getRecords());
        if (Boolean.TRUE.equals(overdueOnly)) {
            vos = vos.stream().filter(WorkOrderVO::overdue).toList();
        }
        return PageResult.of(vos, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public WorkOrderDetailVO detail(Long id) {
        DataScopeService.DataScope scope = dataScopeService.current();
        WorkOrder order = requireOrder(id);
        requireAccess(order, scope);
        WorkOrderVO vo = toVOList(List.of(order)).get(0);
        return new WorkOrderDetailVO(vo, logsOf(id));
    }

    public List<WorkOrderLogVO> logs(Long id) {
        DataScopeService.DataScope scope = dataScopeService.current();
        requireAccess(requireOrder(id), scope);
        return logsOf(id);
    }

    public WorkOrderStatsVO stats() {
        DataScopeService.DataScope scope = dataScopeService.current();
        LambdaQueryWrapper<WorkOrder> wrapper = Wrappers.<WorkOrder>lambdaQuery();
        applyScope(wrapper, scope);
        List<WorkOrder> orders = workOrderMapper.selectList(wrapper);
        LocalDateTime now = LocalDateTime.now();
        long pending = 0, processing = 0, rectified = 0, confirmed = 0, closed = 0, overdue = 0, escalated = 0;
        for (WorkOrder o : orders) {
            switch (o.getStatus() == null ? "" : o.getStatus()) {
                case WorkOrderStateMachine.PENDING -> pending++;
                case WorkOrderStateMachine.PROCESSING -> processing++;
                case WorkOrderStateMachine.RECTIFIED -> rectified++;
                case WorkOrderStateMachine.CONFIRMED -> confirmed++;
                case WorkOrderStateMachine.CLOSED -> closed++;
                default -> {
                }
            }
            if (!WorkOrderStateMachine.CLOSED.equals(o.getStatus()) && o.getDeadline() != null && o.getDeadline().isBefore(now)) {
                overdue++;
            }
            if (o.getEscalated() != null && o.getEscalated() == 1) {
                escalated++;
            }
        }
        return new WorkOrderStatsVO(orders.size(), pending, processing, rectified, confirmed, closed, overdue, escalated);
    }

    // ------------------------------------------------------------------
    // 人工创建与状态流转
    // ------------------------------------------------------------------

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO createManual(WorkOrderCreateRequest req) {
        LoginUser user = UserContext.require();
        DataScopeService.DataScope scope = dataScopeService.current();
        if ("MERCHANT".equals(user.role()) || "STUDENT".equals(user.role())) {
            throw BusinessException.forbidden("仅管理员或食堂负责人可创建工单");
        }
        if ("CANTEEN".equals(scope.scope()) && !Objects.equals(scope.canteenId(), req.canteenId())) {
            throw BusinessException.forbidden("数据权限限制：只能为本食堂创建工单");
        }
        Canteen canteen = canteenMapper.selectById(req.canteenId());
        if (canteen == null) {
            throw BusinessException.notFound("食堂不存在");
        }
        Stall stall = null;
        if (req.stallId() != null) {
            stall = stallMapper.selectById(req.stallId());
            if (stall == null) {
                throw BusinessException.notFound("窗口不存在");
            }
            if (!Objects.equals(stall.getCanteenId(), req.canteenId())) {
                throw BusinessException.of("窗口不属于所选食堂");
            }
        }
        Dish dish = null;
        if (req.dishId() != null) {
            dish = dishMapper.selectById(req.dishId());
            if (dish == null) {
                throw BusinessException.notFound("菜品不存在");
            }
            if (!Objects.equals(dish.getCanteenId(), req.canteenId())) {
                throw BusinessException.of("菜品不属于所选食堂");
            }
            if (stall != null && !Objects.equals(dish.getStallId(), stall.getId())) {
                throw BusinessException.of("菜品不属于所选窗口");
            }
            if (stall == null && dish.getStallId() != null) {
                stall = stallMapper.selectById(dish.getStallId());
            }
        }
        String type = TYPES.contains(req.type()) ? req.type() : "RECTIFY";
        String severity = SEVERITIES.contains(req.severity()) ? req.severity() : "MEDIUM";
        LocalDateTime deadline = req.deadline() != null ? req.deadline() : deadlineOf(severity);
        WorkOrder order = createInternal(req.title().trim(), type, "MANUAL", null, req.canteenId(),
                stall != null ? stall.getId() : null, dish != null ? dish.getId() : null,
                req.description().trim(), severity, deadline, req.assigneeId(), user.id(), user.nickname());
        notifyCreated(order);
        return toVOList(List.of(workOrderMapper.selectById(order.getId()))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO start(Long id, String remark) {
        LoginUser user = UserContext.require();
        WorkOrder order = requireOrder(id);
        requireHandleAccess(order, dataScopeService.current());
        WorkOrderStateMachine.assertCanTransit(order.getStatus(), WorkOrderStateMachine.PROCESSING);
        LocalDateTime now = LocalDateTime.now();
        workOrderMapper.update(null, Wrappers.<WorkOrder>lambdaUpdate()
                .eq(WorkOrder::getId, id)
                .set(WorkOrder::getStatus, WorkOrderStateMachine.PROCESSING)
                .set(WorkOrder::getHandlerId, user.id())
                .set(WorkOrder::getHandledAt, now)
                .set(WorkOrder::getUpdateTime, now));
        addLog(id, "START", order.getStatus(), WorkOrderStateMachine.PROCESSING, user.id(), user.nickname(),
                StringUtils.hasText(remark) ? remark : "开始处理整改工单");
        notifyCreator(order, "整改工单已开始处理", "工单 " + order.getOrderNo() + "「" + order.getTitle() + "」已由 " + user.nickname() + " 开始处理。");
        return toVOList(List.of(workOrderMapper.selectById(id))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO rectify(Long id, WorkOrderRectifyRequest req) {
        LoginUser user = UserContext.require();
        WorkOrder order = requireOrder(id);
        requireHandleAccess(order, dataScopeService.current());
        WorkOrderStateMachine.assertCanTransit(order.getStatus(), WorkOrderStateMachine.RECTIFIED);
        LocalDateTime now = LocalDateTime.now();
        workOrderMapper.update(null, Wrappers.<WorkOrder>lambdaUpdate()
                .eq(WorkOrder::getId, id)
                .set(WorkOrder::getStatus, WorkOrderStateMachine.RECTIFIED)
                .set(WorkOrder::getMeasure, req.measure().trim())
                .set(WorkOrder::getHandlerId, user.id())
                .set(WorkOrder::getUpdateTime, now));
        addLog(id, "RECTIFY", order.getStatus(), WorkOrderStateMachine.RECTIFIED, user.id(), user.nickname(),
                "提交整改措施：" + req.measure().trim());
        notifyCreator(order, "整改工单待验收", "工单 " + order.getOrderNo() + " 已提交整改措施，请及时验收。");
        // 通知食堂负责人验收
        notificationService.pushToCanteenManagers(order.getCanteenId(), NotificationService.TYPE_WORK_ORDER,
                "整改工单待验收：" + order.getTitle(),
                "工单 " + order.getOrderNo() + " 已提交整改措施：" + req.measure().trim(),
                "WORK_ORDER", order.getId(), "/manager/workorders");
        return toVOList(List.of(workOrderMapper.selectById(id))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO confirm(Long id, WorkOrderConfirmRequest req) {
        LoginUser user = UserContext.require();
        WorkOrder order = requireOrder(id);
        DataScopeService.DataScope scope = dataScopeService.current();
        requireConfirmAccess(order, scope);
        boolean accepted = Boolean.TRUE.equals(req.accepted());
        String target = accepted ? WorkOrderStateMachine.CONFIRMED : WorkOrderStateMachine.PROCESSING;
        WorkOrderStateMachine.assertCanTransit(order.getStatus(), target);
        LocalDateTime now = LocalDateTime.now();
        String remark = StringUtils.hasText(req.remark()) ? req.remark().trim()
                : (accepted ? "验收通过" : "验收不通过，退回整改");
        workOrderMapper.update(null, Wrappers.<WorkOrder>lambdaUpdate()
                .eq(WorkOrder::getId, id)
                .set(WorkOrder::getStatus, target)
                .set(WorkOrder::getResultRemark, remark)
                .set(WorkOrder::getUpdateTime, now));
        addLog(id, accepted ? "CONFIRM" : "REJECT", order.getStatus(), target, user.id(), user.nickname(), remark);
        notifyOwner(order, accepted ? "整改验收通过" : "整改验收未通过",
                "工单 " + order.getOrderNo() + "「" + order.getTitle() + "」" + (accepted ? "已验收通过。" : "被退回，请继续整改：") + remark);
        notifyCreator(order, accepted ? "整改工单验收通过" : "整改工单验收未通过",
                "工单 " + order.getOrderNo() + " " + remark);
        return toVOList(List.of(workOrderMapper.selectById(id))).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO close(Long id, String remark) {
        LoginUser user = UserContext.require();
        WorkOrder order = requireOrder(id);
        requireConfirmAccess(order, dataScopeService.current());
        WorkOrderStateMachine.assertCanTransit(order.getStatus(), WorkOrderStateMachine.CLOSED);
        LocalDateTime now = LocalDateTime.now();
        String note = StringUtils.hasText(remark) ? remark.trim() : "工单关闭归档";
        workOrderMapper.update(null, Wrappers.<WorkOrder>lambdaUpdate()
                .eq(WorkOrder::getId, id)
                .set(WorkOrder::getStatus, WorkOrderStateMachine.CLOSED)
                .set(WorkOrder::getResultRemark, note)
                .set(WorkOrder::getClosedAt, now)
                .set(WorkOrder::getUpdateTime, now));
        addLog(id, "CLOSE", order.getStatus(), WorkOrderStateMachine.CLOSED, user.id(), user.nickname(), note);
        notifyOwner(order, "整改工单已关闭", "工单 " + order.getOrderNo() + " 已关闭归档：" + note);
        notifyCreator(order, "整改工单已关闭", "工单 " + order.getOrderNo() + " 已关闭归档：" + note);
        return toVOList(List.of(workOrderMapper.selectById(id))).get(0);
    }

    // ------------------------------------------------------------------
    // 超时升级：定时扫描 + 手动触发（演示/测试用）
    // ------------------------------------------------------------------

    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    @Transactional(rollbackFor = Exception.class)
    public int scanOverdue() {
        LocalDateTime now = LocalDateTime.now();
        List<WorkOrder> list = workOrderMapper.selectList(Wrappers.<WorkOrder>lambdaQuery()
                .ne(WorkOrder::getStatus, WorkOrderStateMachine.CLOSED)
                .eq(WorkOrder::getEscalated, 0)
                .lt(WorkOrder::getDeadline, now));
        int count = 0;
        for (WorkOrder o : list) {
            int level = (o.getEscalateLevel() == null ? 0 : o.getEscalateLevel()) + 1;
            workOrderMapper.update(null, Wrappers.<WorkOrder>lambdaUpdate()
                    .eq(WorkOrder::getId, o.getId())
                    .set(WorkOrder::getEscalated, 1)
                    .set(WorkOrder::getEscalateLevel, level)
                    .set(WorkOrder::getUpdateTime, now));
            addLog(o.getId(), "ESCALATE", o.getStatus(), o.getStatus(), null, "系统定时任务",
                    "超过整改时限，自动升级（第 " + level + " 次）并通知管理员与食堂负责人");
            String title = "工单超时升级：" + o.getTitle();
            String content = "工单 " + o.getOrderNo() + " 已超过整改截止时间，当前状态 " + o.getStatus() + "，请立即跟进。";
            notificationService.pushToRole("ADMIN", NotificationService.TYPE_WORK_ORDER, title, content,
                    "WORK_ORDER", o.getId(), "/admin/workorders");
            notificationService.pushToCanteenManagers(o.getCanteenId(), NotificationService.TYPE_WORK_ORDER, title, content,
                    "WORK_ORDER", o.getId(), "/manager/workorders");
            count++;
        }
        if (count > 0) {
            log.info("工单超时升级扫描完成，共升级 {} 个工单", count);
        }
        return count;
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private WorkOrder createInternal(String title, String type, String source, Long sourceId,
                                     Long canteenId, Long stallId, Long dishId, String description,
                                     String severity, LocalDateTime deadline, Long assigneeId, Long createdBy,
                                     String operatorName) {
        LocalDateTime now = LocalDateTime.now();
        WorkOrder order = new WorkOrder();
        order.setOrderNo(nextOrderNo(now));
        order.setTitle(title.length() > 120 ? title.substring(0, 120) : title);
        order.setType(type);
        order.setSource(source);
        order.setSourceId(sourceId);
        order.setCanteenId(canteenId);
        order.setStallId(stallId);
        order.setDishId(dishId);
        order.setDescription(description);
        order.setSeverity(severity);
        order.setStatus(WorkOrderStateMachine.PENDING);
        order.setAssigneeId(assigneeId);
        order.setDeadline(deadline);
        order.setEscalateLevel(0);
        order.setEscalated(0);
        order.setCreatedBy(createdBy);
        order.setCreateTime(now);
        order.setUpdateTime(now);
        workOrderMapper.insert(order);
        addLog(order.getId(), "CREATE", null, WorkOrderStateMachine.PENDING, createdBy, operatorName,
                "REVIEW".equals(source) ? "关联评价 #" + sourceId + " 自动生成工单" : "人工创建工单");
        return order;
    }

    private void notifyCreated(WorkOrder order) {
        String title = "新的整改工单：" + order.getTitle();
        String content = "工单号 " + order.getOrderNo() + "，严重程度 " + order.getSeverity()
                + "，请于 " + order.getDeadline().format(DateTimeFormatter.ofPattern("MM-dd HH:mm")) + " 前完成整改。";
        notifyOwner(order, title, content);
        notificationService.pushToCanteenManagers(order.getCanteenId(), NotificationService.TYPE_WORK_ORDER, title, content,
                "WORK_ORDER", order.getId(), "/manager/workorders");
        notificationService.pushToRole("ADMIN", NotificationService.TYPE_WORK_ORDER, title, content,
                "WORK_ORDER", order.getId(), "/admin/workorders");
    }

    private void notifyOwner(WorkOrder order, String title, String content) {
        if (order.getStallId() == null) {
            return;
        }
        Stall stall = stallMapper.selectById(order.getStallId());
        if (stall != null && stall.getOwnerId() != null) {
            notificationService.push(stall.getOwnerId(), NotificationService.TYPE_WORK_ORDER, title, content,
                    "WORK_ORDER", order.getId(), "/merchant/workorders");
        }
    }

    private void notifyCreator(WorkOrder order, String title, String content) {
        LoginUser current = UserContext.get();
        Long creator = order.getCreatedBy();
        if (creator != null && (current == null || !creator.equals(current.id()))) {
            notificationService.push(creator, NotificationService.TYPE_WORK_ORDER, title, content,
                    "WORK_ORDER", order.getId(), "/notifications");
        }
    }

    private void addLog(Long orderId, String action, String from, String to, Long operatorId, String operatorName, String remark) {
        WorkOrderLog entry = new WorkOrderLog();
        entry.setWorkOrderId(orderId);
        entry.setAction(action);
        entry.setFromStatus(from);
        entry.setToStatus(to);
        entry.setOperatorId(operatorId);
        entry.setOperatorName(operatorName);
        entry.setRemark(remark == null ? null : (remark.length() > 500 ? remark.substring(0, 500) : remark));
        entry.setCreateTime(LocalDateTime.now());
        logMapper.insert(entry);
    }

    private List<WorkOrderLogVO> logsOf(Long orderId) {
        return logMapper.selectList(Wrappers.<WorkOrderLog>lambdaQuery()
                        .eq(WorkOrderLog::getWorkOrderId, orderId)
                        .orderByAsc(WorkOrderLog::getCreateTime).orderByAsc(WorkOrderLog::getId))
                .stream()
                .map(l -> new WorkOrderLogVO(l.getId(), l.getAction(), l.getFromStatus(), l.getToStatus(),
                        l.getOperatorId(), l.getOperatorName(), l.getRemark(), l.getCreateTime()))
                .toList();
    }

    private WorkOrder requireOrder(Long id) {
        WorkOrder order = workOrderMapper.selectById(id);
        if (order == null) {
            throw BusinessException.notFound("工单不存在");
        }
        return order;
    }

    private void applyScope(LambdaQueryWrapper<WorkOrder> wrapper, DataScopeService.DataScope scope) {
        switch (scope.scope() == null ? "SELF" : scope.scope()) {
            case "ALL" -> {
            }
            case "CANTEEN" -> {
                if (scope.canteenId() == null) {
                    wrapper.apply("1 = 0");
                } else {
                    wrapper.eq(WorkOrder::getCanteenId, scope.canteenId());
                }
            }
            case "STALL" -> {
                if (scope.stallIds().isEmpty()) {
                    wrapper.apply("1 = 0");
                } else {
                    wrapper.in(WorkOrder::getStallId, scope.stallIds());
                }
            }
            default -> wrapper.eq(WorkOrder::getCreatedBy, scope.userId());
        }
    }

    private boolean canAccess(WorkOrder order, DataScopeService.DataScope scope) {
        return switch (scope.scope() == null ? "SELF" : scope.scope()) {
            case "ALL" -> true;
            case "CANTEEN" -> scope.canteenId() != null && scope.canteenId().equals(order.getCanteenId());
            case "STALL" -> order.getStallId() != null && scope.stallIds().contains(order.getStallId());
            default -> scope.userId() != null && scope.userId().equals(order.getCreatedBy());
        };
    }

    private void requireAccess(WorkOrder order, DataScopeService.DataScope scope) {
        if (!canAccess(order, scope)) {
            throw BusinessException.forbidden("数据权限限制：无权访问该工单");
        }
    }

    private void requireHandleAccess(WorkOrder order, DataScopeService.DataScope scope) {
        requireAccess(order, scope);
        if ("SELF".equals(scope.scope())) {
            throw BusinessException.forbidden("无权处理该工单");
        }
    }

    private void requireConfirmAccess(WorkOrder order, DataScopeService.DataScope scope) {
        if (!"ALL".equals(scope.scope()) && !"CANTEEN".equals(scope.scope())) {
            throw BusinessException.forbidden("仅管理员或食堂负责人可验收/关闭工单");
        }
        requireAccess(order, scope);
    }

    private LocalDateTime deadlineOf(String severity) {
        LocalDateTime now = LocalDateTime.now();
        return switch (severity == null ? "MEDIUM" : severity) {
            case "CRITICAL" -> now.plusHours(4);
            case "HIGH" -> now.plusHours(8);
            case "LOW" -> now.plusHours(48);
            default -> now.plusHours(24);
        };
    }

    private String nextOrderNo(LocalDateTime now) {
        return "WO" + now.format(NO_FORMAT) + String.format("%02d", ThreadLocalRandom.current().nextInt(100));
    }

    private List<WorkOrderVO> toVOList(List<WorkOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> canteenIds = orders.stream().map(WorkOrder::getCanteenId).filter(Objects::nonNull).distinct().toList();
        List<Long> stallIds = orders.stream().map(WorkOrder::getStallId).filter(Objects::nonNull).distinct().toList();
        List<Long> dishIds = orders.stream().map(WorkOrder::getDishId).filter(Objects::nonNull).distinct().toList();
        List<Long> userIds = orders.stream()
                .flatMap(o -> java.util.stream.Stream.of(o.getHandlerId(), o.getCreatedBy()))
                .filter(Objects::nonNull).distinct().toList();

        Map<Long, String> canteenNames = canteenIds.isEmpty() ? Map.of()
                : canteenMapper.selectBatchIds(canteenIds).stream().collect(Collectors.toMap(Canteen::getId, Canteen::getName, (a, b) -> a));
        Map<Long, String> stallNames = stallIds.isEmpty() ? Map.of()
                : stallMapper.selectBatchIds(stallIds).stream().collect(Collectors.toMap(Stall::getId, Stall::getName, (a, b) -> a));
        Map<Long, String> dishNames = dishIds.isEmpty() ? Map.of()
                : dishMapper.selectBatchIds(dishIds).stream().collect(Collectors.toMap(Dish::getId, Dish::getName, (a, b) -> a));
        Map<Long, String> userNames = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, User::getNickname, (a, b) -> a));

        LocalDateTime now = LocalDateTime.now();
        List<WorkOrderVO> result = new ArrayList<>(orders.size());
        for (WorkOrder o : orders) {
            boolean overdue = !WorkOrderStateMachine.CLOSED.equals(o.getStatus())
                    && o.getDeadline() != null && o.getDeadline().isBefore(now);
            result.add(new WorkOrderVO(
                    o.getId(), o.getOrderNo(), o.getTitle(), o.getType(), o.getSource(), o.getSourceId(),
                    o.getCanteenId(), o.getCanteenId() == null ? null : canteenNames.get(o.getCanteenId()),
                    o.getStallId(), o.getStallId() == null ? null : stallNames.get(o.getStallId()),
                    o.getDishId(), o.getDishId() == null ? null : dishNames.get(o.getDishId()),
                    o.getDescription(), o.getSeverity(), o.getStatus(),
                    o.getAssigneeId(), o.getHandlerId(), o.getHandlerId() == null ? null : userNames.get(o.getHandlerId()),
                    o.getDeadline(), o.getMeasure(), o.getResultRemark(),
                    o.getEscalateLevel(), o.getEscalated(), overdue,
                    o.getCreatedBy(), o.getCreatedBy() == null ? null : userNames.get(o.getCreatedBy()),
                    o.getCreateTime(), o.getUpdateTime(), o.getHandledAt(), o.getClosedAt()
            ));
        }
        return result;
    }
}