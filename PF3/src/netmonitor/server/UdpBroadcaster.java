package netmonitor.server;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class UdpBroadcaster {
    private static final int SERVER_UDP_PORT = 6000;
    private final DatagramSocket socket;
    private final ClientRegistry registry;

    public UdpBroadcaster(ClientRegistry registry) throws SocketException {
        this.registry = registry;
        this.socket = new DatagramSocket(SERVER_UDP_PORT);
    }

    public void broadcast(String message) {
        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        
        // Copia defensiva: no bloquea ClientRegistry durante el envío por red
        List<ClientInfo> snapshot = registry.obtenirCopiaClients();

        synchronized (socket) {
            if (socket.isClosed()) {
                return;
            }
            for (ClientInfo client : snapshot) {
                try {
                    DatagramPacket packet = new DatagramPacket(
                        data,
                        data.length,
                        client.getAddress(),
                        client.getUdpPort()
                    );
                    socket.send(packet);
                } catch (IOException e) {
                    System.err.println("Error enviant UDP a " + client + ": " + e.getMessage());
                }
            }
        }
    }

    public void close() {
        synchronized (socket) {
            if (!socket.isClosed()) {
                socket.close();
            }
        }
    }
}