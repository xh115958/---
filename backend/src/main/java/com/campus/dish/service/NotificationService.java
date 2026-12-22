package com.campus.dish.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.BusinessException;
import com.campus.dish.common.PageResult;
import com.campus.dish.dto.NotificationVO;
import com.campus.dish.entity.Notification;
import com.campus.dish.entity.User;
import com.campus.dish.mapper.NotificationMapper;
import com.campus.dish.mapper.UserMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 消息通知中心：审核结果、商家回复、举报处理、整改工单、系统通知统一投递。
 * 预留 type=RESERVATION（预约到期提醒），后续接入预约取餐模块时直接复用 push()。
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    public static final String TYPE_SYSTEM = "SYSTEM";
    public static final String TYPE_REVIEW_AUDIT = "REVIEW_AUDIT";
    public static final String TYPE_MERCHANT_REPLY = "MERCHANT_REPLY";
    public static final String TYPE_REPORT = "REPORT";
    public static final String TYPE_WORK_ORDER = "WORK_ORDER";
    public static final String TYPE_RESERVATION = "RESERVATION";

    private final NotificationMapper notificationMapper;
    private final UserMapper userMapper;

    public void push(Long userId, String type, String title, String content,
                     String bizType, Long bizId, String link) {
        if (userId == null) {
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(StringUtils.hasText(type) ? type : TYPE_SYSTEM);
        n.setTitle(title == null ? "系统通知" : (title.length() > 100 ? title.substring(0, 100) : title));
        n.setContent(content == null ? null : (content.length() > 500 ? content.substring(0, 500) : content));
        n.setBizType(bizType);
        n.setBizId(bizId);
        n.setLink(link);
        n.setIsRead(0);
        n.setCreateTime(LocalDateTime.now());
        notificationMapper.insert(n);
    }

    public void pushBatch(Collection<Long> userIds, String type, String title, String content,
                          String bizType, Long bizId, String link) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        for (Long userId : new LinkedHashSet<>(userIds)) {
            push(userId, type, title, content, bizType, bizId, link);
        }
    }

    public PageResult<NotificationVO> page(String type, Integer isRead, Integer page, Integer size) {
        LoginUser user = UserContext.require();
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        LambdaQueryWrapper<Notification> wrapper = Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, user.id())
                .eq(StringUtils.hasText(type), Notification::getType, type)
                .eq(isRead != null, Notification::getIsRead, isRead)
                .orderByDesc(Notification::getCreateTime)
                .orderByDesc(Notification::getId);
        Page<Notification> p = notificationMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<NotificationVO> list = new ArrayList<>();
        for (Notification n : p.getRecords()) {
            list.add(toVO(n));
        }
        return PageResult.of(list, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public long unreadCount() {
        LoginUser user = UserContext.require();
        Long count = notificationMapper.selectCount(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, user.id())
                .eq(Notification::getIsRead, 0));
        return count == null ? 0 : count;
    }

    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long id) {
        LoginUser user = UserContext.require();
        Notification n = notificationMapper.selectById(id);
        if (n == null) {
            throw BusinessException.notFound("通知不存在");
        }
        if (!n.getUserId().equals(user.id())) {
            throw BusinessException.forbidden("无权操作该通知");
        }
        if (n.getIsRead() != null && n.getIsRead() == 1) {
            return;
        }
        notificationMapper.update(null, Wrappers.<Notification>lambdaUpdate()
                .eq(Notification::getId, id)
                .set(Notification::getIsRead, 1)
                .set(Notification::getReadTime, LocalDateTime.now()));
    }

    @Transactional(rollbackFor = Exception.class)
    public int markAllRead() {
        LoginUser user = UserContext.require();
        return notificationMapper.update(null, Wrappers.<Notification>lambdaUpdate()
                .eq(Notification::getUserId, user.id())
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1)
                .set(Notification::getReadTime, LocalDateTime.now()));
    }

    /** 给指定角色的全部正常用户发通知（超级管理员没有 canteen_id 约束） */
    public void pushToRole(String role, String type, String title, String content,
                           String bizType, Long bizId, String link) {
        List<User> users = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .eq(User::getRole, role).eq(User::getStatus, 1));
        pushBatch(users.stream().map(User::getId).toList(), type, title, content, bizType, bizId, link);
    }

    /** 给某食堂的负责人发通知（CANTEEN 数据权限场景） */
    public void pushToCanteenManagers(Long canteenId, String type, String title, String content,
                                      String bizType, Long bizId, String link) {
        if (canteenId == null) {
            return;
        }
        List<User> users = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .eq(User::getRole, "CANTEEN_MANAGER")
                .eq(User::getCanteenId, canteenId)
                .eq(User::getStatus, 1));
        pushBatch(users.stream().map(User::getId).toList(), type, title, content, bizType, bizId, link);
    }

    private NotificationVO toVO(Notification n) {
        return new NotificationVO(n.getId(), n.getType(), n.getTitle(), n.getContent(), n.getBizType(), n.getBizId(),
                n.getLink(), n.getIsRead(), n.getReadTime(), n.getCreateTime());
    }
}