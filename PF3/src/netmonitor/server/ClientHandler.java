package netmonitor.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ClientRegistry registry;
    private final UdpBroadcaster broadcaster;
    private final TcpServer server;

    public ClientHandler(Socket socket, ClientRegistry registry, UdpBroadcaster broadcaster, TcpServer server) {
        this.socket = socket;
        this.registry = registry;
        this.broadcaster = broadcaster;
        this.server = server;
    }

    @Override
    public void run() {
        ClientInfo clientInfo = null;
        String clientIp = socket.getInetAddress().getHostAddress();

        try (
            socket;
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            // 1. Fase de registre (Handshake): el primer missatge ha de ser UDPPORT <port_udp_client>
            String handshake = in.readLine();
            if (handshake == null || !handshake.startsWith("UDPPORT ")) {
                out.println("ERROR Handshake invàlid. S'esperava UDPPORT <port>");
                return;
            }

            int udpPort;
            try {
                udpPort = Integer.parseInt(handshake.substring(8).trim());
            } catch (NumberFormatException e) {
                out.println("ERROR Port UDP invàlid");
                return;
            }

            clientInfo = new ClientInfo(socket.getInetAddress(), udpPort);
            registry.registrarClient(clientInfo);

            System.out.println("[SERVER] Client registrat: " + clientInfo);
            broadcaster.broadcast("NEW_CLIENT|" + clientIp + " s'ha connectat");
            broadcaster.broadcast("TOTAL Actualment hi ha " + registry.getTotalClients() + " clients connectats");

            // 2. Protocol de Comandes TCP
            String linia;
            while ((linia = in.readLine()) != null) {
                String trimmed = linia.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }

                String[] parts = trimmed.split(" ", 2);
                String comanda = parts[0].toUpperCase();

                switch (comanda) {
                    case "TIME":
                        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
                        out.println(hora);
                        break;

                    case "ECHO":
                        String text = (parts.length > 1) ? parts[1] : "";
                        out.println("OK");
                        broadcaster.broadcast("MSG|" + clientIp + ": " + text);
                        break;

                    case "COUNT":
                        out.println("CLIENTS|" + registry.getTotalClients());
                        break;

                    case "BYE":
                        out.println("BYE");
                        return;

                    case "SHUTDOWN":
                        if (socket.getInetAddress().isLoopbackAddress()) {
                            out.println("OK El servidor s'està apagant...");
                            broadcaster.broadcast("SERVER_DOWN|El servidor s'apaga");
                            server.shutdown();
                            return;
                        } else {
                            out.println("ERROR Permís denegat");
                        }
                        break;

                    default:
                        out.println("ERROR Comanda desconeguda: " + comanda);
                        break;
                }
            }
        } catch (IOException e) {
            System.out.println("[SERVER] Connexió interrompuda amb " + clientIp + " (" + e.getMessage() + ")");
        } finally {
            // 3. Neteja garantida
            if (clientInfo != null) {
                registry.eliminarClient(clientInfo);
                System.out.println("[SERVER] Client eliminat: " + clientInfo);
                broadcaster.broadcast("CLIENT_LEFT|" + clientIp + " s'ha desconnectat");
                broadcaster.broadcast("TOTAL Actualment hi ha " + registry.getTotalClients() + " clients connectats");
            }
        }
    }
}