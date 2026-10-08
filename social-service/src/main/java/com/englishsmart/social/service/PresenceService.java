package com.englishsmart.social.service;

import java.util.Set;

public interface PresenceService {
    void heartbeat(Long userId);
    void setOffline(Long userId);
    boolean isUserOnline(Long userId);
    Set<Long> getOnlineUserIds();
}
