package com.legacyminecraft.poseidon.network.netty;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class ProxyProtocolHandlerTest {

    private static final InetSocketAddress PROXY_ADDRESS = new InetSocketAddress(InetAddress.ofLiteral("10.0.0.5"), 40000);
    private static final byte[] V2_SIGNATURE = ByteBufUtil.decodeHexDump("0d0a0d0a000d0a515549540a");
    // A beta handshake packet: id 2, then the name "ab" as a UTF-16 string
    private static final byte[] HANDSHAKE = ByteBufUtil.decodeHexDump("02000200610062");

    private final List<InetSocketAddress> clientAddresses = new ArrayList<>();
    private final EmbeddedChannel channel = new EmbeddedChannel();

    ProxyProtocolHandlerTest() {
        ProxyProtocolHandler.install(this.channel, PROXY_ADDRESS, TimeUnit.SECONDS.toNanos(30), this.clientAddresses::add);
    }

    @AfterEach
    void closeChannel() {
        this.channel.finishAndReleaseAll();
    }

    @Test
    void readsClientAddressFromV1Header() {
        this.channel.writeInbound(v1Header("PROXY TCP4 203.0.113.7 10.0.0.9 51234 25565\r\n"));

        assertThat(this.clientAddresses).containsExactly(address("203.0.113.7", 51234));
    }

    @Test
    void readsClientAddressFromV2Header() {
        ByteBuf header = Unpooled.buffer()
                .writeBytes(V2_SIGNATURE)
                .writeByte(0x21) // version 2, PROXY command
                .writeByte(0x11) // TCP over IPv4
                .writeShort(12)
                .writeBytes(new byte[] {(byte) 203, 0, 113, 7})
                .writeBytes(new byte[] {10, 0, 0, 9})
                .writeShort(51234)
                .writeShort(25565);
        this.channel.writeInbound(header);

        assertThat(this.clientAddresses).containsExactly(address("203.0.113.7", 51234));
    }

    @Test
    void readsIpv6ClientAddress() {
        this.channel.writeInbound(v1Header("PROXY TCP6 2001:db8::7 2001:db8::9 51234 25565\r\n"));

        assertThat(this.clientAddresses).containsExactly(address("2001:db8::7", 51234));
    }

    @Test
    void usesRawAddressForLocalCommand() {
        ByteBuf header = Unpooled.buffer()
                .writeBytes(V2_SIGNATURE)
                .writeByte(0x20) // version 2, LOCAL command
                .writeByte(0x00)
                .writeShort(0);
        this.channel.writeInbound(header);

        assertThat(this.clientAddresses).containsExactly(PROXY_ADDRESS);
    }

    @Test
    void usesRawAddressForUnknownProtocol() {
        this.channel.writeInbound(v1Header("PROXY UNKNOWN\r\n"));

        assertThat(this.clientAddresses).containsExactly(PROXY_ADDRESS);
    }

    @Test
    void passesOnBytesThatFollowTheHeaderAndLeavesThePipeline() {
        ByteBuf data = v1Header("PROXY TCP4 203.0.113.7 10.0.0.9 51234 25565\r\n").writeBytes(HANDSHAKE);
        this.channel.writeInbound(data);

        ByteBuf passedOn = this.channel.readInbound();
        assertThat(ByteBufUtil.getBytes(passedOn)).isEqualTo(HANDSHAKE);
        passedOn.release();
        assertThat(this.channel.pipeline().names()).noneMatch(name -> name.startsWith("proxy-protocol"));
    }

    @Test
    void waitsForHeaderSplitAcrossReads() {
        this.channel.writeInbound(v1Header("PROXY TCP4 203.0.113.7 "));
        assertThat(this.clientAddresses).isEmpty();

        this.channel.writeInbound(v1Header("10.0.0.9 51234 25565\r\n"));
        assertThat(this.clientAddresses).containsExactly(address("203.0.113.7", 51234));
    }

    @Test
    void closesConnectionWithoutHeader() {
        // A v1 header is at most 108 bytes long, so the decoder gives up once it has read that many without finding one
        this.channel.writeInbound(Unpooled.wrappedBuffer(HANDSHAKE, new byte[128]));

        assertThat(this.clientAddresses).isEmpty();
        assertThat(this.channel.isOpen()).isFalse();
    }

    @Test
    void closesConnectionWithMalformedHeader() {
        this.channel.writeInbound(v1Header("PROXY TCP4 not-an-address 10.0.0.9 51234 25565\r\n"));

        assertThat(this.clientAddresses).isEmpty();
        assertThat(this.channel.isOpen()).isFalse();
    }

    private static ByteBuf v1Header(String header) {
        return Unpooled.buffer().writeBytes(header.getBytes(StandardCharsets.US_ASCII));
    }

    private static InetSocketAddress address(String address, int port) {
        return new InetSocketAddress(InetAddress.ofLiteral(address), port);
    }
}
