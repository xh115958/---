package com.campus.dish.service;

import com.campus.dish.entity.PointLedger;
import com.campus.dish.entity.Review;
import com.campus.dish.entity.ReviewLike;
import com.campus.dish.entity.UserPoints;
import com.campus.dish.mapper.PointLedgerMapper;
import com.campus.dish.mapper.PointRedemptionMapper;
import com.campus.dish.mapper.PointRewardMapper;
import com.campus.dish.mapper.ReviewLikeMapper;
import com.campus.dish.mapper.UserMapper;
import com.campus.dish.mapper.UserPointsMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PointsServiceTest {

    @Mock
    private UserPointsMapper userPointsMapper;
    @Mock
    private PointLedgerMapper pointLedgerMapper;
    @Mock
    private PointRewardMapper pointRewardMapper;
    @Mock
    private PointRedemptionMapper pointRedemptionMapper;
    @Mock
    private ReviewLikeMapper reviewLikeMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PointsService pointsService;

    private UserPoints account(int balance, int earned, int spent) {
        UserPoints acc = new UserPoints();
        acc.setUserId(2L);
        acc.setBalance(balance);
        acc.setTotalEarned(earned);
        acc.setTotalSpent(spent);
        return acc;
    }

    private Review review(Long id, Long authorId) {
        Review r = new Review();
        r.setId(id);
        r.setUserId(authorId);
        return r;
    }

    private ReviewLike like(Long id, Long likerId) {
        ReviewLike l = new ReviewLike();
        l.setId(id);
        l.setUserId(likerId);
        return l;
    }

    // ---------------------- 等级计算 ----------------------

    @Test
    void levelOfShouldMatchThresholds() {
        PointsService.LevelInfo lv1 = PointsService.levelOf(0);
        assertEquals(1, lv1.level());
        assertEquals("新手食客", lv1.name());
        assertEquals(100, lv1.nextLevelAt());
        assertEquals(0, lv1.progress());

        PointsService.LevelInfo lv2 = PointsService.levelOf(100);
        assertEquals(2, lv2.level());
        assertEquals("校园吃货", lv2.name());
        assertEquals(300, lv2.nextLevelAt());
        assertEquals(0, lv2.progress());

        PointsService.LevelInfo lv3 = PointsService.levelOf(500);
        assertEquals(3, lv3.level());
        assertEquals("美食达人", lv3.name());
        assertEquals(700, lv3.nextLevelAt());
        assertEquals(50, lv3.progress());

        PointsService.LevelInfo lv5 = PointsService.levelOf(2000);
        assertEquals(5, lv5.level());
        assertEquals("食光传奇", lv5.name());
        assertNull(lv5.nextLevelAt());
        assertEquals(100, lv5.progress());

        assertEquals(1, PointsService.levelOf(-5).level());
    }

    // ---------------------- 发放与幂等 ----------------------

    @Test
    void grantShouldAddBalanceAndWriteLedger() {
        when(userPointsMapper.selectById(2L)).thenReturn(account(0, 0, 0));
        when(userPointsMapper.selectForUpdate(2L)).thenReturn(account(0, 0, 0));
        when(pointLedgerMapper.selectCount(any())).thenReturn(0L);

        boolean granted = pointsService.grant(2L, PointsService.BIZ_REVIEW_APPROVED, 100L, 15, "评价通过审核奖励（含图）");

        assertTrue(granted);
        ArgumentCaptor<UserPoints> accCaptor = ArgumentCaptor.forClass(UserPoints.class);
        verify(userPointsMapper).updateById(accCaptor.capture());
        assertEquals(15, accCaptor.getValue().getBalance());
        assertEquals(15, accCaptor.getValue().getTotalEarned());
        assertEquals(0, accCaptor.getValue().getTotalSpent());

        ArgumentCaptor<PointLedger> ledgerCaptor = ArgumentCaptor.forClass(PointLedger.class);
        verify(pointLedgerMapper).insert(ledgerCaptor.capture());
        assertEquals(15, ledgerCaptor.getValue().getChangeAmount());
        assertEquals(15, ledgerCaptor.getValue().getBalanceAfter());
        assertEquals(PointsService.BIZ_REVIEW_APPROVED, ledgerCaptor.getValue().getBizType());
    }

    @Test
    void grantShouldBeIdempotentForSameBusinessEvent() {
        when(userPointsMapper.selectById(2L)).thenReturn(account(10, 10, 0));
        when(userPointsMapper.selectForUpdate(2L)).thenReturn(account(10, 10, 0));
        when(pointLedgerMapper.selectCount(any())).thenReturn(1L);

        boolean granted = pointsService.grant(2L, PointsService.BIZ_REVIEW_APPROVED, 100L, 10, "重复触发");

        assertFalse(granted);
        verify(userPointsMapper, never()).updateById(any(UserPoints.class));
        verify(pointLedgerMapper, never()).insert(any(PointLedger.class));
    }

    // ---------------------- 扣回 ----------------------

    @Test
    void deductShouldClampToZeroWhenBalanceIsInsufficient() {
        when(userPointsMapper.selectById(2L)).thenReturn(account(3, 12, 0));
        when(userPointsMapper.selectForUpdate(2L)).thenReturn(account(3, 12, 0));
        when(pointLedgerMapper.selectCount(any())).thenReturn(0L);

        int actual = pointsService.deduct(2L, PointsService.BIZ_REVIEW_REVOKED, 100L, 10, "评价被删除，扣回评价奖励");

        assertEquals(3, actual);
        ArgumentCaptor<UserPoints> accCaptor = ArgumentCaptor.forClass(UserPoints.class);
        verify(userPointsMapper).updateById(accCaptor.capture());
        assertEquals(0, accCaptor.getValue().getBalance());
        assertEquals(9, accCaptor.getValue().getTotalEarned());

        ArgumentCaptor<PointLedger> ledgerCaptor = ArgumentCaptor.forClass(PointLedger.class);
        verify(pointLedgerMapper).insert(ledgerCaptor.capture());
        assertEquals(-3, ledgerCaptor.getValue().getChangeAmount());
        assertEquals(0, ledgerCaptor.getValue().getBalanceAfter());
        assertTrue(ledgerCaptor.getValue().getDescription().contains("余额不足"));
    }

    @Test
    void deductShouldBeIdempotent() {
        when(userPointsMapper.selectById(2L)).thenReturn(account(10, 10, 0));
        when(userPointsMapper.selectForUpdate(2L)).thenReturn(account(10, 10, 0));
        when(pointLedgerMapper.selectCount(any())).thenReturn(1L);

        int actual = pointsService.deduct(2L, PointsService.BIZ_REVIEW_REVOKED, 100L, 10, "重复扣回");

        assertEquals(0, actual);
        verify(userPointsMapper, never()).updateById(any(UserPoints.class));
        verify(pointLedgerMapper, never()).insert(any(PointLedger.class));
    }

    // ---------------------- 业务事件联动 ----------------------

    @Test
    void reviewApprovedWithImagesShouldGrantFifteenPoints() {
        when(userPointsMapper.selectById(2L)).thenReturn(account(0, 0, 0));
        when(userPointsMapper.selectForUpdate(2L)).thenReturn(account(0, 0, 0));
        when(pointLedgerMapper.selectCount(any())).thenReturn(0L);

        assertTrue(pointsService.onReviewApproved(review(1L, 2L), true));

        ArgumentCaptor<PointLedger> captor = ArgumentCaptor.forClass(PointLedger.class);
        verify(pointLedgerMapper).insert(captor.capture());
        assertEquals(15, captor.getValue().getChangeAmount());
        assertEquals(PointsService.BIZ_REVIEW_APPROVED, captor.getValue().getBizType());
        assertEquals(1L, captor.getValue().getBizId());
    }

    @Test
    void selfLikeShouldNotGrantPoints() {
        boolean granted = pointsService.onReviewLike(review(1L, 2L), like(9L, 2L));

        assertFalse(granted);
        verify(userPointsMapper, never()).selectForUpdate(anyLong());
    }

    @Test
    void likeShouldStopWhenDailyCapReached() {
        when(pointLedgerMapper.sumSince(eq(2L), eq(PointsService.BIZ_REVIEW_LIKE), any())).thenReturn(20);

        boolean granted = pointsService.onReviewLike(review(1L, 2L), like(9L, 3L));

        assertFalse(granted);
        verify(pointLedgerMapper, never()).insert(any(PointLedger.class));
    }

    @Test
    void likeShouldGrantTwoPointsUnderCap() {
        when(pointLedgerMapper.sumSince(eq(2L), eq(PointsService.BIZ_REVIEW_LIKE), any())).thenReturn(18);
        when(userPointsMapper.selectById(2L)).thenReturn(account(40, 40, 0));
        when(userPointsMapper.selectForUpdate(2L)).thenReturn(account(40, 40, 0));
        when(pointLedgerMapper.selectCount(any())).thenReturn(0L);

        assertTrue(pointsService.onReviewLike(review(1L, 2L), like(9L, 3L)));

        ArgumentCaptor<PointLedger> captor = ArgumentCaptor.forClass(PointLedger.class);
        verify(pointLedgerMapper).insert(captor.capture());
        assertEquals(2, captor.getValue().getChangeAmount());
        assertEquals(PointsService.BIZ_REVIEW_LIKE, captor.getValue().getBizType());
    }

    @Test
    void unlikeWithoutLedgerShouldDoNothing() {
        when(pointLedgerMapper.selectOne(any())).thenReturn(null);

        assertEquals(0, pointsService.onReviewUnlike(2L, 9L));
        verify(userPointsMapper, never()).selectForUpdate(anyLong());
    }

    @Test
    void revokingApprovedReviewShouldClawBackApprovalAndActiveLikePoints() {
        PointLedger approval = new PointLedger();
        approval.setChangeAmount(10);
        PointLedger likeLedger = new PointLedger();
        likeLedger.setChangeAmount(2);
        when(pointLedgerMapper.selectOne(any())).thenReturn(approval, likeLedger);
        when(reviewLikeMapper.selectList(any())).thenReturn(List.of(like(9L, 3L)));
        when(userPointsMapper.selectById(2L)).thenReturn(account(12, 12, 0));
        when(userPointsMapper.selectForUpdate(2L)).thenReturn(account(12, 12, 0));
        when(pointLedgerMapper.selectCount(any())).thenReturn(0L);

        pointsService.onReviewRevoked(2L, 1L);

        ArgumentCaptor<PointLedger> captor = ArgumentCaptor.forClass(PointLedger.class);
        verify(pointLedgerMapper, times(2)).insert(captor.capture());
        List<PointLedger> inserted = captor.getAllValues();
        assertEquals(PointsService.BIZ_REVIEW_REVOKED, inserted.get(0).getBizType());
        assertEquals(-10, inserted.get(0).getChangeAmount());
        assertEquals(PointsService.BIZ_LIKE_REVOKED, inserted.get(1).getBizType());
        assertEquals(-2, inserted.get(1).getChangeAmount());
        assertEquals(9L, inserted.get(1).getBizId());
    }
}