package com.unexus.voidcore.game

import android.content.Context
import android.net.wifi.WifiManager
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Zero-internet Local Wi-Fi / Hotspot 2-Player Co-op using UDP sockets on port 45454.
 * Uses separate receive thread and bounded send executor so outgoing packets never deadlock
 * behind blocking socket.receive() calls.
 */
class LocalCoopManager(private val context: Context) {

    companion object {
        const val PORT = 45454
        const val DISCOVERY_PORT = 48912
    }

    data class DiscoveredRoom(
        val hostName: String,
        val ip: String,
        val port: Int,
        val lastSeenMs: Long
    )

    enum class Role { NONE, HOST, CLIENT }

    @Volatile var role: Role = Role.NONE
        private set
    @Volatile var isConnected: Boolean = false
        private set
    @Volatile var statusText: String = "غير متصل"
        private set
    @Volatile var hostIpDisplay: String = "192.168.43.1"
        private set
    @Volatile var lastPacketReceivedMs: Long = 0L
        private set

    val isConnectionHealthy: Boolean
        get() = isConnected && (System.currentTimeMillis() - lastPacketReceivedMs) < 2500L

    // Remote player input (read by Host)
    @Volatile var remoteInputX: Float = 0f
    @Volatile var remoteInputY: Float = 0f
    val remoteDashRequested = AtomicBoolean(false)

    // Latest state snapshot (read by Client)
    @Volatile var latestStatePacket: String? = null

    // Discovered LAN rooms (populated while browsing/joining)
    val discoveredRooms = CopyOnWriteArrayList<DiscoveredRoom>()
    private val discoveryRunning = AtomicBoolean(false)
    private var discoverySocket: DatagramSocket? = null
    private var discoveryThread: Thread? = null

    private var socket: DatagramSocket? = null
    @Volatile private var peerAddress: InetAddress? = null
    @Volatile private var peerPort: Int = PORT
    private val running = AtomicBoolean(false)
    private var recvThread: Thread? = null
    private var sendExecutor: ExecutorService? = null
    private var lastSendMs = 0L
    private var lastHostStateSendMs = 0L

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

    private fun createSendExecutor(): ExecutorService {
        return ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS,
            ArrayBlockingQueue(8),
            ThreadPoolExecutor.DiscardOldestPolicy()
        )
    }

    fun startDiscoveryListener() {
        stopDiscovery()
        discoveredRooms.clear()
        discoveryRunning.set(true)
        val t = Thread({
            try {
                val ds = DatagramSocket(DISCOVERY_PORT).apply {
                    broadcast = true
                    soTimeout = 500
                }
                discoverySocket = ds
                val buf = ByteArray(512)
                while (discoveryRunning.get()) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        ds.receive(pkt)
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        if (msg.startsWith("VC_DISCOVER|")) {
                            val parts = msg.split("|")
                            if (parts.size >= 4) {
                                val hName = parts[1]
                                val ip = parts[2].ifBlank { pkt.address.hostAddress ?: "" }
                                if (ip.isEmpty()) continue
                                val port = parts[3].toIntOrNull() ?: PORT
                                val now = System.currentTimeMillis()
                                discoveredRooms.removeAll { it.ip == ip || now - it.lastSeenMs > 4500L }
                                discoveredRooms.add(DiscoveredRoom(hName, ip, port, now))
                            }
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        val now = System.currentTimeMillis()
                        discoveredRooms.removeAll { now - it.lastSeenMs > 4500L }
                    }
                }
            } catch (_: Exception) {
            }
        }, "VoidCore-DiscoveryListener")
        t.isDaemon = true
        discoveryThread = t
        t.start()
    }

    fun startHostDiscoveryBroadcast(hostName: String = android.os.Build.MODEL ?: "VOID-HOST") {
        stopDiscovery()
        discoveryRunning.set(true)
        val ip = getLocalIpAddress()
        val payload = "VC_DISCOVER|$hostName|$ip|$PORT".toByteArray(Charsets.UTF_8)
        val t = Thread({
            try {
                val ds = DatagramSocket().apply { broadcast = true }
                discoverySocket = ds
                val bcastAddr = InetAddress.getByName("255.255.255.255")
                while (discoveryRunning.get() && running.get()) {
                    try {
                        ds.send(DatagramPacket(payload, payload.size, bcastAddr, DISCOVERY_PORT))
                    } catch (_: Exception) {
                    }
                    try {
                        Thread.sleep(1000L)
                    } catch (_: InterruptedException) {
                        break
                    }
                }
            } catch (_: Exception) {
            }
        }, "VoidCore-DiscoveryBroadcast")
        t.isDaemon = true
        discoveryThread = t
        t.start()
    }

    fun stopDiscovery() {
        discoveryRunning.set(false)
        try {
            discoverySocket?.close()
        } catch (_: Exception) {
        }
        discoverySocket = null
        discoveryThread?.interrupt()
        discoveryThread = null
    }

    fun startHost(onClientJoined: () -> Unit) {
        stop()
        role = Role.HOST
        isConnected = false
        hostIpDisplay = getLocalIpAddress()
        statusText = "في انتظار اللاعب الثاني على $hostIpDisplay:$PORT"
        running.set(true)
        sendExecutor = createSendExecutor()
        startHostDiscoveryBroadcast()

        val t = Thread({
            try {
                val sock = DatagramSocket(PORT)
                sock.soTimeout = 400
                socket = sock
                val buf = ByteArray(1024)
                while (running.get()) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        sock.receive(pkt)
                        lastPacketReceivedMs = System.currentTimeMillis()
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        peerAddress = pkt.address
                        peerPort = pkt.port
                        if (msg.startsWith("JOIN")) {
                            if (!isConnected) {
                                isConnected = true
                                statusText = "متصل مع ${pkt.address.hostAddress}"
                                sendRaw("WELCOME")
                                onClientJoined()
                            } else {
                                sendRaw("WELCOME")
                            }
                        } else if (msg.startsWith("IN:")) {
                            val parts = msg.removePrefix("IN:").split(",")
                            if (parts.size >= 3) {
                                remoteInputX = (parts[0].toFloatOrNull() ?: 0f).coerceIn(-1f, 1f)
                                remoteInputY = (parts[1].toFloatOrNull() ?: 0f).coerceIn(-1f, 1f)
                                if (parts[2] == "1") remoteDashRequested.set(true)
                            }
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        if (isConnected && System.currentTimeMillis() - lastPacketReceivedMs > 1200L) {
                            remoteInputX = 0f
                            remoteInputY = 0f
                        }
                    }
                }
            } catch (e: Exception) {
                statusText = "خطأ في الشبكة: ${e.message}"
            }
        }, "VoidCore-CoopHostRecv")
        t.isDaemon = true
        recvThread = t
        t.start()
    }

    fun joinHost(targetIp: String, onConnected: () -> Unit) {
        stop()
        role = Role.CLIENT
        isConnected = false
        hostIpDisplay = targetIp.trim()
        statusText = "جاري الاتصال بـ $hostIpDisplay..."
        running.set(true)
        sendExecutor = createSendExecutor()

        val t = Thread({
            try {
                val addr = InetAddress.getByName(hostIpDisplay)
                peerAddress = addr
                peerPort = PORT
                val sock = DatagramSocket()
                sock.soTimeout = 400
                socket = sock
                sendRaw("JOIN")

                val buf = ByteArray(8192)
                var lastJoinPing = System.currentTimeMillis()
                while (running.get()) {
                    if (!isConnected && System.currentTimeMillis() - lastJoinPing > 500L) {
                        lastJoinPing = System.currentTimeMillis()
                        sendRaw("JOIN")
                    }
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        sock.receive(pkt)
                        lastPacketReceivedMs = System.currentTimeMillis()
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
        }, "VoidCore-CoopClientRecv")
        t.isDaemon = true
        recvThread = t
        t.start()
    }

    fun sendClientInput(dx: Float, dy: Float, dash: Boolean) {
        if (role != Role.CLIENT || !running.get()) return
        val now = System.currentTimeMillis()
        if (!dash && now - lastSendMs < 33L) return // 30 Hz responsive input
        lastSendMs = now
        val payload = "IN:%.3f,%.3f,%d".format(java.util.Locale.US, dx.coerceIn(-1f, 1f), dy.coerceIn(-1f, 1f), if (dash) 1 else 0)
        sendExecutor?.execute { sendRaw(payload) }
    }

    fun sendHostState(engine: GameEngine, isPaused: Boolean = false) {
        if (role != Role.HOST || !isConnected || !running.get()) return
        val now = System.currentTimeMillis()
        if (now - lastHostStateSendMs < 40L) return // 25 Hz sync
        lastHostStateSendMs = now

        val sb = StringBuilder(768)
        sb.append("ST:")
        sb.append(engine.playerX.toInt()).append(',')
        sb.append(engine.playerY.toInt()).append(',')
        sb.append(engine.hp.toInt()).append(',')
        sb.append(engine.maxHp.toInt()).append(',')
        sb.append(if (engine.p1Downed) 1 else 0).append(',')
        sb.append("%.2f".format(java.util.Locale.US, engine.p1ReviveProgress)).append(',')
        sb.append(engine.p2X.toInt()).append(',')
        sb.append(engine.p2Y.toInt()).append(',')
        sb.append(engine.p2Hp.toInt()).append(',')
        sb.append(engine.p2MaxHp.toInt()).append(',')
        sb.append(if (engine.p2Downed) 1 else 0).append(',')
        sb.append("%.2f".format(java.util.Locale.US, engine.p2ReviveProgress)).append(',')
        sb.append(engine.wave).append(',')
        sb.append(engine.kills).append(',')
        sb.append(engine.runGold).append(',')
        sb.append(if (isPaused) 1 else 0).append(',')
        sb.append("%.2f".format(java.util.Locale.US, engine.playerAngle)).append(',')
        sb.append("%.2f".format(java.util.Locale.US, engine.p2Angle)).append('|')

        val maxEnemies = engine.enemies.size.coerceAtMost(28)
        for (i in 0 until maxEnemies) {
            val e = engine.enemies[i]
            if (i > 0) sb.append(';')
            sb.append(e.type.ordinal).append(',').append(e.x.toInt()).append(',').append(e.y.toInt())
        }
        sb.append('|')
        val maxProj = engine.projectiles.size.coerceAtMost(24)
        for (i in 0 until maxProj) {
            val p = engine.projectiles[i]
            if (i > 0) sb.append(';')
            sb.append(p.x.toInt()).append(',').append(p.y.toInt()).append(',').append(p.color)
        }
        val packetStr = sb.toString()
        sendExecutor?.execute { sendRaw(packetStr) }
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
        stopDiscovery()
        running.set(false)
        isConnected = false
        role = Role.NONE
        statusText = "غير متصل"
        remoteInputX = 0f
        remoteInputY = 0f
        remoteDashRequested.set(false)
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
        recvThread?.interrupt()
        recvThread = null
        sendExecutor?.shutdownNow()
        sendExecutor = null
        latestStatePacket = null
    }
}
