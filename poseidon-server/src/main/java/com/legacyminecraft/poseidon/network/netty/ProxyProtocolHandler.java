package com.legacyminecraft.poseidon.network.netty;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.haproxy.HAProxyCommand;
import io.netty.handler.codec.haproxy.HAProxyMessage;
import io.netty.handler.codec.haproxy.HAProxyMessageDecoder;
import io.netty.handler.codec.haproxy.HAProxyProxiedProtocol.AddressFamily;
import io.netty.handler.timeout.ReadTimeoutException;
import io.netty.handler.timeout.ReadTimeoutHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Reads the PROXY protocol header that a layer 4 proxy sends ahead of the
 * Minecraft stream, then hands the client address it carries to a callback
 * and leaves the pipeline. The callback sets up the rest of the pipeline.
 */
public final class ProxyProtocolHandler extends SimpleChannelInboundHandler<HAProxyMessage> {

    private static final Logger log = LoggerFactory.getLogger(ProxyProtocolHandler.class);

    private static final String TIMEOUT_HANDLER = "proxy-protocol-timeout";
    private static final String DECODER = "proxy-protocol-decoder";
    private static final String HANDLER = "proxy-protocol-handler";

    private final InetSocketAddress rawAddress;
    private final Consumer<InetSocketAddress> onClientAddress;

    private ProxyProtocolHandler(InetSocketAddress rawAddress, Consumer<InetSocketAddress> onClientAddress) {
        this.rawAddress = rawAddress;
        this.onClientAddress = onClientAddress;
    }

    /**
     * Makes the channel expect a PROXY protocol header before anything else.
     *
     * @param channel the channel of the new connection
     * @param rawAddress the address the connection was made from
     * @param timeoutNanos how long to wait for the header
     * @param onClientAddress called on the channel's event loop with the
     *                        client address once the header has been read
     */
    public static void install(
            Channel channel,
            InetSocketAddress rawAddress,
            long timeoutNanos,
            Consumer<InetSocketAddress> onClientAddress) {
        channel.pipeline()
                .addLast(TIMEOUT_HANDLER, new ReadTimeoutHandler(timeoutNanos, TimeUnit.NANOSECONDS))
                .addLast(DECODER, new HAProxyMessageDecoder())
                .addLast(HANDLER, new ProxyProtocolHandler(rawAddress, onClientAddress));
    }

    static InetSocketAddress resolveClientAddress(HAProxyMessage message, InetSocketAddress rawAddress) {
        // LOCAL is the proxy talking for itself, such as a health check, and carries no client address
        String sourceAddress = message.sourceAddress();
        if (message.command() == HAProxyCommand.LOCAL || sourceAddress == null) {
            return rawAddress;
        }

        AddressFamily addressFamily = message.proxiedProtocol().addressFamily();
        if (addressFamily != AddressFamily.AF_IPv4 && addressFamily != AddressFamily.AF_IPv6) {
            return rawAddress;
        }

        return new InetSocketAddress(InetAddress.ofLiteral(sourceAddress), message.sourcePort());
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, HAProxyMessage message) {
        InetSocketAddress clientAddress = resolveClientAddress(message, this.rawAddress);

        // The decoder removes itself after this read and passes on any bytes that followed the header
        ctx.pipeline().remove(TIMEOUT_HANDLER);
        this.onClientAddress.accept(clientAddress);
        ctx.pipeline().remove(this);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        // A client that connects without a proxy sends a short handshake and then waits, so it ends up here by timing out
        if (cause instanceof ReadTimeoutException) {
            log.warn("Closing connection from {}: no PROXY protocol header received in time", this.rawAddress);
        } else {
            // The decoder's own exception arrives wrapped in a DecoderException
            Throwable reason = cause instanceof DecoderException && cause.getCause() != null ? cause.getCause() : cause;
            log.warn("Closing connection from {}: invalid PROXY protocol header ({})", this.rawAddress, reason.getMessage());
        }
        ctx.close();
    }
}
