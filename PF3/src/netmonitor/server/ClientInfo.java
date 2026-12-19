package netmonitor.server;

import java.net.InetAddress;
import java.util.Objects;

public class ClientInfo {
    private final InetAddress address;
    private final int udpPort;

    public ClientInfo(InetAddress address, int udpPort) {
        this.address = address;
        this.udpPort = udpPort;
    }

    public InetAddress getAddress() {
        return address;
    }

    public int getUdpPort() {
        return udpPort;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ClientInfo that = (ClientInfo) o;
        return udpPort == that.udpPort && Objects.equals(address, that.address);
    }

    @Override
    public int hashCode() {
        return Objects.hash(address, udpPort);
    }

    @Override
    public String toString() {
        return address.getHostAddress() + ":" + udpPort;
    }
}