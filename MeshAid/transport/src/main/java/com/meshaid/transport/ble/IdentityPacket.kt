package com.meshaid.transport.ble

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Identity packet exchanged between two devices immediately after
 * BLE GATT connection establishment and MTU negotiation.
 *
 * Protocol flow:
 * 1. Client connects → MTU negotiation → services discovered
 * 2. Client writes its IdentityPacket to WRITE characteristic
 * 3. Server receives it, verifies signature, responds with its own via NOTIFY
 * 4. Client receives server's IdentityPacket, verifies signature
 * 5. Both sides now know each other's display name + public key
 *
 * Wire format (manual, no protobuf dependency in :transport):
 * [2 bytes: displayName length] [displayName UTF-8 bytes]
 * [2 bytes: publicKey length]   [publicKey bytes]
 * [2 bytes: signature length]   [signature bytes]
 * [4 bytes: appVersion]
 */
data class IdentityPacket(
    /** User-chosen display name (e.g. "Alice") */
    val displayName: String,

    /** ECDSA P-256 public key (X.509 encoded) */
    val publicKey: ByteArray,

    /** ECDSA signature over (displayName bytes + publicKey bytes + appVersion byte) */
    val signature: ByteArray,

    /** App protocol version for forward compatibility */
    val appVersion: Int = 1
) {
    companion object {
        /**
         * Serialize an IdentityPacket to bytes for wire transfer.
         */
        fun serialize(packet: IdentityPacket): ByteArray {
            val nameBytes = packet.displayName.toByteArray(Charsets.UTF_8)
            val totalSize = 2 + nameBytes.size +
                2 + packet.publicKey.size +
                2 + packet.signature.size +
                4
            val buf = ByteBuffer.allocate(totalSize).order(ByteOrder.BIG_ENDIAN)

            buf.putShort(nameBytes.size.toShort())
            buf.put(nameBytes)

            buf.putShort(packet.publicKey.size.toShort())
            buf.put(packet.publicKey)

            buf.putShort(packet.signature.size.toShort())
            buf.put(packet.signature)

            buf.putInt(packet.appVersion)

            return buf.array()
        }

        /**
         * Deserialize bytes back to an IdentityPacket.
         * Returns null if deserialization fails.
         */
        fun deserialize(data: ByteArray): IdentityPacket? {
            return try {
                val buf = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN)

                val nameLen = buf.short.toInt() and 0xFFFF
                val nameBytes = ByteArray(nameLen)
                buf.get(nameBytes)

                val pubKeyLen = buf.short.toInt() and 0xFFFF
                val pubKeyBytes = ByteArray(pubKeyLen)
                buf.get(pubKeyBytes)

                val sigLen = buf.short.toInt() and 0xFFFF
                val sigBytes = ByteArray(sigLen)
                buf.get(sigBytes)

                val appVersion = buf.int

                IdentityPacket(
                    displayName = String(nameBytes, Charsets.UTF_8),
                    publicKey = pubKeyBytes,
                    signature = sigBytes,
                    appVersion = appVersion
                )
            } catch (e: Exception) {
                null
            }
        }

        /**
         * Build the data that gets signed: displayName + publicKey + appVersion.
         * Both sides compute this independently to verify authenticity.
         */
        fun buildSignableData(displayName: String, publicKey: ByteArray, appVersion: Int): ByteArray {
            val nameBytes = displayName.toByteArray(Charsets.UTF_8)
            val versionByte = byteArrayOf(appVersion.toByte())
            return nameBytes + publicKey + versionByte
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is IdentityPacket) return false
        return displayName == other.displayName &&
            publicKey.contentEquals(other.publicKey) &&
            signature.contentEquals(other.signature) &&
            appVersion == other.appVersion
    }

    override fun hashCode(): Int {
        var result = displayName.hashCode()
        result = 31 * result + publicKey.contentHashCode()
        result = 31 * result + signature.contentHashCode()
        result = 31 * result + appVersion
        return result
    }
}
