package com.englishsmart.notification.dispatcher.worker;

import com.englishsmart.notification.entity.DeliveryAttempt;
import com.englishsmart.notification.entity.NotificationEvent;
import com.englishsmart.notification.enums.NotificationChannel;

public interface ChannelDeliveryWorker {
    NotificationChannel getChannel();
    void deliver(DeliveryAttempt attempt, NotificationEvent event) throws Exception;
}
