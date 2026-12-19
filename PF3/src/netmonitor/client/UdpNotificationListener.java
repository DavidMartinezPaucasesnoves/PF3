package netmonitor.client;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

public class UdpNotificationListener implements Runnable {
    private static final int BUFFER_SIZE = 1024;
    private final DatagramSocket socketUdp;

    public UdpNotificationListener(DatagramSocket socketUdp) {
        this.socketUdp = socketUdp;
    }

    @Override
    public void run() {
        byte[] buffer = new byte[BUFFER_SIZE];

        while (!socketUdp.isClosed()) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socketUdp.receive(packet);

                String message = new String(
                    packet.getData(),
                    0,
                    packet.getLength(),
                    StandardCharsets.UTF_8
                );
                System.out.println("\n[ALERTA UDP] " + message);
                System.out.print("> ");
            } catch (SocketException e) {
                // Cierre esperado cuando TcpClient cierra el DatagramSocket al salir
                if (!socketUdp.isClosed()) {
                    System.err.println("\nError en el socket UDP: " + e.getMessage());
                }
                break;
            } catch (IOException e) {
                System.err.println("\nError rebent notificació UDP: " + e.getMessage());
            }
        }
    }
}