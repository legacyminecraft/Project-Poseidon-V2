package com.legacyminecraft.poseidon.config.type;

import org.spongepowered.configurate.serialize.ScalarSerializer;
import org.spongepowered.configurate.serialize.SerializationException;

import java.lang.reflect.Type;
import java.net.InetAddress;
import java.util.function.Predicate;

/**
 * A block of IP addresses in CIDR notation, such as {@code 10.0.0.0/8} or
 * {@code 2001:db8::/32}. A plain address is a block that holds only itself.
 */
public record InetAddressRange(InetAddress address, int prefixLength) {

    public static final Serializer SERIALIZER = new Serializer();

    public InetAddressRange {
        int maxPrefixLength = address.getAddress().length * 8;
        if (prefixLength < 0 || prefixLength > maxPrefixLength) {
            throw new IllegalArgumentException("Invalid prefix length '" + prefixLength + "': must be between 0 and " + maxPrefixLength);
        }
    }

    public static InetAddressRange of(String range) {
        String value = range.trim();
        int separator = value.indexOf('/');
        if (separator == -1) {
            InetAddress address = InetAddress.ofLiteral(value);
            return new InetAddressRange(address, address.getAddress().length * 8);
        }

        InetAddress address = InetAddress.ofLiteral(value.substring(0, separator));
        String prefixLength = value.substring(separator + 1);
        try {
            return new InetAddressRange(address, Integer.parseInt(prefixLength));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid prefix length '" + prefixLength + "': must be an integer");
        }
    }

    public boolean contains(InetAddress other) {
        byte[] network = this.address.getAddress();
        byte[] candidate = other.getAddress();
        if (network.length != candidate.length) {
            return false;
        }

        int wholeBytes = this.prefixLength / 8;
        for (int i = 0; i < wholeBytes; i++) {
            if (network[i] != candidate[i]) {
                return false;
            }
        }

        int remainingBits = this.prefixLength % 8;
        if (remainingBits == 0) {
            return true;
        }

        int mask = (0xFF << (8 - remainingBits)) & 0xFF;
        return (network[wholeBytes] & mask) == (candidate[wholeBytes] & mask);
    }

    @Override
    public String toString() {
        String hostAddress = this.address.getHostAddress();
        boolean singleAddress = this.prefixLength == this.address.getAddress().length * 8;
        return singleAddress ? hostAddress : hostAddress + "/" + this.prefixLength;
    }

    public static final class Serializer extends ScalarSerializer<InetAddressRange> {
        private Serializer() {
            super(InetAddressRange.class);
        }

        @Override
        public InetAddressRange deserialize(Type type, Object obj) throws SerializationException {
            try {
                return InetAddressRange.of(String.valueOf(obj));
            } catch (IllegalArgumentException e) {
                throw new SerializationException(e);
            }
        }

        @Override
        protected Object serialize(InetAddressRange range, Predicate<Class<?>> typeSupported) {
            return range.toString();
        }
    }
}
