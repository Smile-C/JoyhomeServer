package com.smile.joyhomeserver.service;

import com.smile.joyhomeserver.dto.IpLocation;
import org.springframework.stereotype.Service;

/**
 * IP 属地基础服务。当前不把 IP 发送给第三方，局域网地址明确标记为“局域网”。
 * 公网城市需要配置本地 GeoIP 数据库或经授权的查询服务后再补充。
 */
@Service
public class IpLocationService {

    public IpLocation lookup(String rawIp) {
        String ip = normalizeIp(rawIp);
        if (isPrivate(ip)) {
            return new IpLocation(ip, "", "局域网");
        }
        return new IpLocation(ip, "", "未知");
    }

    private String normalizeIp(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String ip = value.trim();
        if (ip.contains(",")) {
            ip = ip.substring(0, ip.indexOf(',')).trim();
        }
        if (ip.startsWith("::ffff:")) {
            ip = ip.substring("::ffff:".length());
        }
        return ip;
    }

    private boolean isPrivate(String ip) {
        if (ip.equals("unknown") || ip.equals("127.0.0.1") || ip.equals("::1")) {
            return true;
        }
        if (ip.startsWith("10.") || ip.startsWith("192.168.")) {
            return true;
        }
        if (ip.startsWith("172.")) {
            String[] parts = ip.split("\\.");
            if (parts.length > 1) {
                try {
                    int second = Integer.parseInt(parts[1]);
                    return second >= 16 && second <= 31;
                } catch (NumberFormatException ignored) {
                    return true;
                }
            }
        }
        String lower = ip.toLowerCase();
        return lower.startsWith("fc") || lower.startsWith("fe80:");
    }
}
