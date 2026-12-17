package com.langclient.app;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

public class SampQuery {

    public static class ServerInfo {
        public String host;
        public int port;
        public boolean online;
        public boolean passworded;
        public int players;
        public int maxPlayers;
        public int pingMs;
        public String hostname = "Offline / Timeout";
        public String gamemode = "-";
        public String language = "-";
    }

    public static ServerInfo query(String host, int port, int timeoutMs) {
        ServerInfo info = new ServerInfo();
        info.host = host;
        info.port = port;

        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(timeoutMs);
            InetAddress addr = InetAddress.getByName(host);
            byte[] ip = addr.getAddress();
            if (ip.length != 4) return info;

            // 1. Ping test (opcode 'p')
            byte[] pingReq = buildHeader(ip, port, (byte) 'p', new byte[]{0x01, 0x02, 0x03, 0x04});
            long start = System.currentTimeMillis();
            socket.send(new DatagramPacket(pingReq, pingReq.length, addr, port));
            byte[] pingBuf = new byte[64];
            socket.receive(new DatagramPacket(pingBuf, pingBuf.length));
            info.pingMs = (int) (System.currentTimeMillis() - start);
            info.online = true;

            // 2. Server info (opcode 'i')
            byte[] infoReq = buildHeader(ip, port, (byte) 'i', new byte[0]);
            socket.send(new DatagramPacket(infoReq, infoReq.length, addr, port));
            byte[] buf = new byte[2048];
            DatagramPacket resp = new DatagramPacket(buf, buf.length);
            socket.receive(resp);

            int len = resp.getLength();
            if (len < 16) return info;

            int idx = 11;
            info.passworded = buf[idx++] != 0;
            info.players = readU16LE(buf, idx);
            idx += 2;
            info.maxPlayers = readU16LE(buf, idx);
            idx += 2;

            int hostLen = readIntLE(buf, idx);
            idx += 4;
            if (idx + hostLen <= len) {
                info.hostname = new String(buf, idx, hostLen, StandardCharsets.ISO_8859_1);
                idx += hostLen;
            }

            if (idx + 4 <= len) {
                int modeLen = readIntLE(buf, idx);
                idx += 4;
                if (idx + modeLen <= len) {
                    info.gamemode = new String(buf, idx, modeLen, StandardCharsets.ISO_8859_1);
                    idx += modeLen;
                }
            }

            if (idx + 4 <= len) {
                int langLen = readIntLE(buf, idx);
                idx += 4;
                if (idx + langLen <= len) {
                    info.language = new String(buf, idx, langLen, StandardCharsets.ISO_8859_1);
                }
            }
        } catch (Exception ignored) {
            info.online = false;
        }
        return info;
    }

    private static byte[] buildHeader(byte[] ip, int port, byte opcode, byte[] extra) {
        byte[] pkt = new byte[11 + extra.length];
        pkt[0] = 'S';
        pkt[1] = 'A';
        pkt[2] = 'M';
        pkt[3] = 'P';
        pkt[4] = ip[0];
        pkt[5] = ip[1];
        pkt[6] = ip[2];
        pkt[7] = ip[3];
        pkt[8] = (byte) (port & 0xFF);
        pkt[9] = (byte) ((port >> 8) & 0xFF);
        pkt[10] = opcode;
        System.arraycopy(extra, 0, pkt, 11, extra.length);
        return pkt;
    }

    private static int readU16LE(byte[] b, int off) {
        return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8);
    }

    private static int readIntLE(byte[] b, int off) {
        return (b[off] & 0xFF)
                | ((b[off + 1] & 0xFF) << 8)
                | ((b[off + 2] & 0xFF) << 16)
                | ((b[off + 3] & 0xFF) << 24);
    }
}
