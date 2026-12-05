package com.unexus.voidcore.game

import android.content.Context
import android.net.wifi.WifiManager
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Zero-internet Local Wi-Fi / Hotspot 2-Player Co-op using UDP sockets on port 45454.
 */
class LocalCoopManager(private val context: Context) {

    companion object {
        const val PORT = 45454
    }

    enum class Role { NONE, HOST, CLIENT }

    @Volatile var role: Role = Role.NONE
        private set
    @Volatile var isConnected: Boolean = false
        private set
    @Volatile var statusText: String = "غير متصل"
        private set
    @Volatile var hostIpDisplay: String = "192.168.43.1"
        private set

    // Remote player input (read by Host)
    @Volatile var remoteInputX: Float = 0f
    @Volatile var remoteInputY: Float = 0f
    @Volatile var remoteDashRequested: Boolean = false

    // Latest state snapshot (read by Client)
    @Volatile var latestStatePacket: String? = null

    private var socket: DatagramSocket? = null
    private var peerAddress: InetAddress? = null
    private var peerPort: Int = PORT
    private val running = AtomicBoolean(false)
    private var ioExecutor: ExecutorService? = null
    private var lastSendMs = 0L

    @Suppress("DEPRECATION")
    fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                if (!intf.isUp || intf.isLoopback) continue
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return "127.0.0.1"
    }

    @Suppress("DEPRECATION")
    fun getSuggestedHostIp(): String {
        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val gw = wm?.dhcpInfo?.gateway ?: 0
            if (gw != 0) {
                val ip = "${gw and 0xFF}.${gw shr 8 and 0xFF}.${gw shr 16 and 0xFF}.${gw shr 24 and 0xFF}"
                if (ip != "0.0.0.0") return ip
            }
        } catch (_: Exception) {
        }
        return "192.168.43.1"
    }

    fun startHost(onClientJoined: () -> Unit) {
        stop()
        role = Role.HOST
        isConnected = false
        hostIpDisplay = getLocalIpAddress()
        statusText = "في انتظار اللاعب الثاني على $hostIpDisplay:$PORT"
        running.set(true)

        val exec = Executors.newSingleThreadExecutor()
        ioExecutor = exec
        exec.execute {
            try {
                val sock = DatagramSocket(PORT)
                sock.soTimeout = 500
                socket = sock
                val buf = ByteArray(1024)
                while (running.get()) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        sock.receive(pkt)
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        peerAddress = pkt.address
                        peerPort = pkt.port
                        if (msg.startsWith("JOIN")) {
                            if (!isConnected) {
                                isConnected = true
                                statusText = "متصل مع ${pkt.address.hostAddress}"
                                sendRaw("WELCOME")
                                onClientJoined()
                            }
                        } else if (msg.startsWith("IN:")) {
                            val parts = msg.removePrefix("IN:").split(",")
                            if (parts.size >= 3) {
                                remoteInputX = parts[0].toFloatOrNull() ?: 0f
                                remoteInputY = parts[1].toFloatOrNull() ?: 0f
                                if (parts[2] == "1") remoteDashRequested = true
                            }
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                    }
                }
            } catch (e: Exception) {
                statusText = "خطأ في الشبكة: ${e.message}"
            }
        }
    }

    fun joinHost(targetIp: String, onConnected: () -> Unit) {
        stop()
        role = Role.CLIENT
        isConnected = false
        hostIpDisplay = targetIp.trim()
        statusText = "جاري الاتصال بـ $hostIpDisplay..."
        running.set(true)

        val exec = Executors.newSingleThreadExecutor()
        ioExecutor = exec
        exec.execute {
            try {
                val addr = InetAddress.getByName(hostIpDisplay)
                peerAddress = addr
                peerPort = PORT
                val sock = DatagramSocket()
                sock.soTimeout = 500
                socket = sock
                sendRaw("JOIN")

                val buf = ByteArray(4096)
                var lastJoinPing = System.currentTimeMillis()
                while (running.get()) {
                    if (!isConnected && System.currentTimeMillis() - lastJoinPing > 600L) {
                        lastJoinPing = System.currentTimeMillis()
                        sendRaw("JOIN")
                    }
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        sock.receive(pkt)
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        if (msg == "WELCOME" && !isConnected) {
                            isConnected = true
                            statusText = "متصل بالمضيف!"
                            onConnected()
                        } else if (msg.startsWith("ST:")) {
                            if (!isConnected) {
                                isConnected = true
                                statusText = "متصل بالمضيف!"
                                onConnected()
                            }
                            latestStatePacket = msg
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                    }
                }
            } catch (e: Exception) {
                statusText = "تعذر الاتصال: ${e.message}"
            }
        }
    }

    fun sendClientInput(dx: Float, dy: Float, dash: Boolean) {
        if (role != Role.CLIENT || !running.get()) return
        val now = System.currentTimeMillis()
        if (!dash && now - lastSendMs < 48L) return
        lastSendMs = now
        val payload = "IN:%.2f,%.2f,%d".format(java.util.Locale.US, dx, dy, if (dash) 1 else 0)
        ioExecutor?.execute { sendRaw(payload) }
    }

    fun sendHostState(engine: GameEngine) {
        if (role != Role.HOST || !isConnected || !running.get()) return
        val now = System.currentTimeMillis()
        if (now - lastSendMs < 50L) return // 20 Hz sync
        lastSendMs = now

        val sb = StringBuilder(512)
        sb.append("ST:")
        sb.append(engine.playerX.toInt()).append(',')
        sb.append(engine.playerY.toInt()).append(',')
        sb.append(engine.hp.toInt()).append(',')
        sb.append(engine.maxHp.toInt()).append(',')
        sb.append(engine.p2X.toInt()).append(',')
        sb.append(engine.p2Y.toInt()).append(',')
        sb.append(engine.p2Hp.toInt()).append(',')
        sb.append(engine.p2MaxHp.toInt()).append(',')
        sb.append(if (engine.p2Downed) 1 else 0).append(',')
        sb.append(engine.wave).append(',')
        sb.append(engine.kills).append(',')
        sb.append(engine.runGold).append('|')

        val maxEnemies = engine.enemies.size.coerceAtMost(24)
        for (i in 0 until maxEnemies) {
            val e = engine.enemies[i]
            if (i > 0) sb.append(';')
            sb.append(e.type.ordinal).append(',').append(e.x.toInt()).append(',').append(e.y.toInt())
        }
        val packetStr = sb.toString()
        ioExecutor?.execute { sendRaw(packetStr) }
    }

    private fun sendRaw(msg: String) {
        try {
            val addr = peerAddress ?: return
            val sock = socket ?: return
            val bytes = msg.toByteArray(Charsets.UTF_8)
            sock.send(DatagramPacket(bytes, bytes.size, addr, peerPort))
        } catch (_: Exception) {
        }
    }

    fun stop() {
        running.set(false)
        isConnected = false
        role = Role.NONE
        statusText = "غير متصل"
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
        ioExecutor?.shutdownNow()
        ioExecutor = null
        latestStatePacket = null
    }
}
