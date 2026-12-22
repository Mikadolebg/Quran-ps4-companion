package io.github.mikadolebg.qurancompanion

import java.net.Inet4Address
import java.net.InetAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubnetTest {
    private fun subnet(address: String, prefix: Int) = Subnet(InetAddress.getByName(address) as Inet4Address, prefix)
    private fun Subnet.addresses() = others.map { it.hostAddress }

    @Test
    fun `a home network has every address but the device's`() {
        val home = subnet("192.168.0.42", 24)
        assertEquals("192.168.0.255", home.broadcast.hostAddress)
        assertEquals(253, home.others.size)
        assertEquals("192.168.0.1", home.addresses().first())
        assertEquals("192.168.0.254", home.addresses().last())
        assertFalse("192.168.0.42" in home.addresses())
    }

    @Test
    fun `a large network is looked at around the device`() {
        val large = subnet("10.1.6.7", 8)
        assertEquals("10.255.255.255", large.broadcast.hostAddress)
        assertEquals(1021, large.others.size)
        assertEquals("10.1.4.1", large.addresses().first())
        assertEquals("10.1.7.254", large.addresses().last())
    }

    @Test
    fun `a network of one or two addresses has no other to ask`() {
        assertTrue(subnet("10.0.0.1", 32).others.isEmpty())
        assertTrue(subnet("10.0.0.1", 31).others.isEmpty())
        assertEquals(listOf("10.0.0.2"), subnet("10.0.0.1", 30).addresses())
    }
}
