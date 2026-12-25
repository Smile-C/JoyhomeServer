package com.smile.joyhomeserver.dto;

/** 当前请求设备的 IP 与属地。 */
public record IpLocation(String ip, String city, String displayName) {
}
