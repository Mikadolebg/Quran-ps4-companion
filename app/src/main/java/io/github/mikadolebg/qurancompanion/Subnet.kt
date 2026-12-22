package io.github.mikadolebg.qurancompanion

import java.net.Inet4Address
import java.net.InetAddress

/** The IPv4 network a device is on, from its own [address] and the length of the network's prefix. */
class Subnet(address: Inet4Address, prefixLength: Int) {
    private val own = address.address.fold(0) { value, byte -> value shl 8 or (byte.toInt() and 0xff) }
    private val prefix = prefixLength.coerceIn(0, 32)

    /** Every address of the network at once. */
    val broadcast: InetAddress = address(own or mask(prefix).inv())

    /** The network's other addresses; of a large network, the [LARGEST] around the device. */
    val others: List<InetAddress>
        get() {
            val mask = mask(prefix.coerceAtLeast(LARGEST_PREFIX))
            val first = own and mask
            // The first address names the network, the last is its broadcast.
            return (1 until mask.inv()).map { first + it }.filter { it != own }.map(::address)
        }

    private companion object {
        /** 1022 addresses: a home's network is a quarter of that. */
        const val LARGEST_PREFIX = 22

        fun mask(prefix: Int) = if (prefix == 0) 0 else -1 shl (32 - prefix)

        fun address(value: Int): InetAddress =
            InetAddress.getByAddress(ByteArray(4) { (value ushr (24 - 8 * it)).toByte() })
    }
}
