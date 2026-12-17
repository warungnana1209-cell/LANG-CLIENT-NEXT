package com.langclient.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

data class SampServerStatus(
    val host: String,
    val port: Int,
    val online: Boolean,
    val pingMs: Int
)

class SampUdpClient(private val timeoutMs: Int = 2500) {

    suspend fun pingServer(host: String, port: Int): SampServerStatus = withContext(Dispatchers.IO) {
        try {
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val addr = InetAddress.getByName(host)
                val ip = addr.address
                if (ip.size != 4) return@withContext SampServerStatus(host, port, false, -1)

                val pkt = ByteArray(15).apply {
                    this[0] = 'S'.code.toByte()
                    this[1] = 'A'.code.toByte()
                    this[2] = 'M'.code.toByte()
                    this[3] = 'P'.code.toByte()
                    this[4] = ip[0]; this[5] = ip[1]; this[6] = ip[2]; this[7] = ip[3]
                    this[8] = (port and 0xFF).toByte()
                    this[9] = ((port ushr 8) and 0xFF).toByte()
                    this[10] = 'p'.code.toByte()
                    this[11] = 0x01; this[12] = 0x02; this[13] = 0x03; this[14] = 0x04
                }
                val start = System.currentTimeMillis()
                socket.send(DatagramPacket(pkt, pkt.size, addr, port))
                val resp = ByteArray(64)
                socket.receive(DatagramPacket(resp, resp.size))
                val ping = (System.currentTimeMillis() - start).toInt()
                SampServerStatus(host, port, true, ping)
            }
        } catch (_: Exception) {
            SampServerStatus(host, port, false, -1)
        }
    }
}
