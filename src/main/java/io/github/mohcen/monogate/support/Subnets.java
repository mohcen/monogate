package io.github.mohcen.monogate.support;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

public final class Subnets {

    private Subnets() {
    }

    public static String of(String ip) {
        if (ip == null || ip.isBlank() || !ip.matches("[0-9a-fA-F:.%]+")) {
            return String.valueOf(ip);
        }
        try {
            InetAddress address = InetAddress.getByName(ip);
            byte[] b = address.getAddress();
            if (address instanceof Inet4Address) {
                return (b[0] & 0xff) + "." + (b[1] & 0xff) + "." + (b[2] & 0xff) + ".0/24";
            }
            if (address instanceof Inet6Address) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 8; i += 2) {
                    sb.append(Integer.toHexString(((b[i] & 0xff) << 8) | (b[i + 1] & 0xff))).append(':');
                }
                return sb.append(":/64").toString();
            }
        } catch (UnknownHostException e) {
            return ip;
        }
        return ip;
    }
}
