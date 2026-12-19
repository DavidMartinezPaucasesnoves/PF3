package netmonitor.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.DatagramSocket;
import java.net.Socket;
import java.util.Scanner;

public class TcpClient {
    private static final String SERVER_HOST = "127.0.0.1";
    private static final int SERVER_TCP_PORT = 5000;

    public static void main(String[] args) {
        try (
            Socket socketTcp = new Socket(SERVER_HOST, SERVER_TCP_PORT);
            DatagramSocket socketUdp = new DatagramSocket();
            BufferedReader in = new BufferedReader(new InputStreamReader(socketTcp.getInputStream()));
            PrintWriter out = new PrintWriter(socketTcp.getOutputStream(), true);
            Scanner scanner = new Scanner(System.in)
        ) {
            int localUdpPort = socketUdp.getLocalPort();

            // Handshake inicial: enviamos nuestro puerto UDP antes de mostrar el menú
            out.println("UDPPORT " + localUdpPort);

            // Arrancamos el hilo de escucha UDP asíncrona
            Thread listenerThread = new Thread(new UdpNotificationListener(socketUdp));
            listenerThread.start();

            System.out.println("Connectat a NetMonitor (" + SERVER_HOST + ":" + SERVER_TCP_PORT + ")");
            System.out.println("Escoltant alertes UDP al port dinàmic: " + localUdpPort);

            boolean running = true;
            while (running) {
                mostrarMenu();
                System.out.print("> ");
                String opcio = scanner.nextLine().trim();

                switch (opcio) {
                    case "1":
                        out.println("TIME");
                        mostrarResposta(in);
                        break;
                    case "2":
                        System.out.print("Text per enviar: ");
                        String text = scanner.nextLine();
                        out.println("ECHO " + text);
                        mostrarResposta(in);
                        break;
                    case "3":
                        out.println("COUNT");
                        mostrarResposta(in);
                        break;
                    case "4":
                        out.println("BYE");
                        mostrarResposta(in);
                        running = false;
                        break;
                    case "5":
                        out.println("SHUTDOWN");
                        String resp = in.readLine();
                        if (resp != null) {
                            System.out.println("Servidor: " + resp);
                            if (!resp.startsWith("ERROR")) {
                                running = false;
                            }
                        } else {
                            running = false;
                        }
                        break;
                    default:
                        System.out.println("Opció no vàlida. Tria entre 1 i 5.");
                }
            }

            // Al salir del try-with-resources se cierran socketTcp y socketUdp automáticamente,
            // lo que hace que listenerThread termine limpiamente.
            socketUdp.close();
            listenerThread.join(1000);
            System.out.println("Sessió tancada correctament.");

        } catch (IOException e) {
            System.err.println("No s'ha pogut connectar amb el servidor: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void mostrarMenu() {
        System.out.println("\n--- MENÚ NETMONITOR ---");
        System.out.println("1. TIME");
        System.out.println("2. ECHO");
        System.out.println("3. COUNT");
        System.out.println("4. BYE");
        System.out.println("5. SHUTDOWN");
    }

    private static void mostrarResposta(BufferedReader in) throws IOException {
        String resposta = in.readLine();
        if (resposta != null) {
            System.out.println("Servidor: " + resposta);
        } else {
            System.out.println("El servidor ha tancat la connexió.");
        }
    }
}