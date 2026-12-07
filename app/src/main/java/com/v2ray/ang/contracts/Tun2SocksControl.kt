package com.v2ray.ang.contracts

/**
 * Controls the tun2socks process that connects the VPN TUN interface to Xray.
 */
interface Tun2SocksControl {
    /** Starts tun2socks and reports whether the native worker started successfully. */
    fun startTun2Socks(): Boolean

    /** Returns whether the native tun2socks worker is still alive. */
    fun isRunning(): Boolean

    /** Stops tun2socks and releases its native worker. */
    fun stopTun2Socks()
}
