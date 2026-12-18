package com.legacyminecraft.poseidon.config.type;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class InetAddressRangeTest {

    @ParameterizedTest
    @CsvSource({
            "10.0.0.0/8, 10.255.3.4, true",
            "10.0.0.0/8, 11.0.0.1, false",
            "192.168.1.0/24, 192.168.1.255, true",
            "192.168.1.0/24, 192.168.2.0, false",
            "198.51.100.64/26, 198.51.100.127, true",
            "198.51.100.64/26, 198.51.100.128, false",
            "203.0.113.7, 203.0.113.7, true",
            "203.0.113.7, 203.0.113.8, false",
            "0.0.0.0/0, 8.8.8.8, true",
            "2001:db8::/32, 2001:db8:ffff::1, true",
            "2001:db8::/32, 2001:db9::1, false",
            "2001:db8::1, 2001:db8::1, true",
            "10.0.0.0/8, 2001:db8::1, false",
            "::/0, 10.0.0.1, false"
    })
    void containsAddressesInsideTheBlock(String range, String address, boolean expected) {
        assertThat(InetAddressRange.of(range).contains(InetAddress.ofLiteral(address))).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.0.0.0/33", "10.0.0.0/-1", "2001:db8::/129", "10.0.0.0/abc", "10.0.0.0/", "example.com/24", ""})
    void rejectsInvalidRanges(String range) {
        assertThatIllegalArgumentException().isThrownBy(() -> InetAddressRange.of(range));
    }

    @Test
    void writesSingleAddressesWithoutPrefixLength() {
        assertThat(InetAddressRange.of("203.0.113.7/32")).hasToString("203.0.113.7");
        assertThat(InetAddressRange.of(" 10.0.0.0/8 ")).hasToString("10.0.0.0/8");
    }
}
