package com.englishsmart.notification.dispatcher;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.Executor;

/**
 * Gửi thông báo ngay sau khi giao dịch tạo thông báo commit, thay vì chờ vòng quét định kỳ.
 * Nhờ vậy vòng quét có thể chạy thưa (ENV NOTIFICATION_DISPATCHER_POLL_MS) để database Neon
 * được ngủ (scale to zero) khi không có người dùng, mà email OTP / push vẫn đi ngay.
 * An toàn khi chạy song song với vòng quét: truy vấn lấy việc dùng FOR UPDATE SKIP LOCKED.
 */
@Component
@Slf4j
public class ImmediateDispatchTrigger {

    private final NotificationAsyncDispatcher dispatcher;
    private final Executor executor;

    public ImmediateDispatchTrigger(NotificationAsyncDispatcher dispatcher,
                                    @Qualifier("applicationTaskExecutor") Executor executor) {
        this.dispatcher = dispatcher;
        this.executor = executor;
    }

    public void dispatchAfterCommit() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    runAsync();
                }
            });
        } else {
            runAsync();
        }
    }

    private void runAsync() {
        executor.execute(() -> {
            try {
                dispatcher.dispatchPendingAttempts();
            } catch (Exception e) {
                // Vòng quét định kỳ vẫn sẽ xử lý lại các việc còn QUEUED
                log.warn("Gửi thông báo ngay thất bại, sẽ chờ vòng quét: {}", e.getMessage());
            }
        });
    }
}
