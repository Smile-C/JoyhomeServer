package com.smile.joyhomeserver.dto;

/**
 * 在线心跳 / 下线请求。
 */
public class PresenceRequest {

    /**
     * 客户端设备标识，同账号多设备时用于区分心跳来源。
     */
    private String deviceId;

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }
}
