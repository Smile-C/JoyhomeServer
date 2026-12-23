package com.smile.joyhomeserver.dto;

import java.util.List;

/**
 * 心跳响应：当前在线成员及服务端判定的超时秒数。
 */
public class PresenceSnapshot {

    private List<Long> onlineUserIds;

    private long timeoutSeconds;

    public PresenceSnapshot() {
    }

    public PresenceSnapshot(List<Long> onlineUserIds, long timeoutSeconds) {
        this.onlineUserIds = onlineUserIds;
        this.timeoutSeconds = timeoutSeconds;
    }

    public List<Long> getOnlineUserIds() {
        return onlineUserIds;
    }

    public void setOnlineUserIds(List<Long> onlineUserIds) {
        this.onlineUserIds = onlineUserIds;
    }

    public long getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(long timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }
}
