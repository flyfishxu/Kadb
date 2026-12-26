package com.flyfishxu.kadb

/**
 * Instance-scoped connection options that affect Kadb's host-side protocol behavior.
 */
data class KadbOptions(
    /**
     * Controls whether the host advertises the `delayed_ack` feature in CNXN.
     */
    val delayedAckMode: DelayedAckMode = DelayedAckMode.AOSP_DEFAULT,

    /** Best effort platform TCP timings; unsupported platforms retain OS defaults. */
    val tcpKeepAlive: TcpKeepAlive? = null
)

/**
 * Policy for host-side `delayed_ack` feature advertisement.
 */
enum class DelayedAckMode {
    /** JVM and iOS honor `ADB_BURST_MODE=1`. Android keeps delayed ACK disabled. */
    AOSP_DEFAULT,

    /** Always advertise `delayed_ack` for this Kadb instance. */
    ENABLED,

    /** Never advertise `delayed_ack` for this Kadb instance. */
    DISABLED
}
