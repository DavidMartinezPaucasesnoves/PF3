package netmonitor.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class TcpServer {
    private static final int TCP_PORT = 5000;

    private final ClientRegistry registry;
    private final UdpBroadcaster broadcaster;
    private final ExecutorService pool;
    private ServerSocket serverSocket;
    private volatile boolean running = true;

    public TcpServer() throws SocketException {
        this.registry = new ClientRegistry();
        this.broadcaster = new UdpBroadcaster(registry);
        this.pool = Executors.newCachedThreadPool();
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(TCP_PORT);
            System.out.println("[SERVER] NetMonitor escoltant TCP al port " + TCP_PORT + " (UDP emissió port 6000)...");

            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    pool.execute(new ClientHandler(clientSocket, registry, broadcaster, this));
                } catch (SocketException e) {
                    if (!running) {
                        System.out.println("[SERVER] ServerSocket tancat per apagada ordenada.");
                        break;
                    }
                    throw e;
                }
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("[SERVER] Error crític: " + e.getMessage());
            }
        } finally {
            cleanup();
        }
    }

    public synchronized void shutdown() {
        if (!running) {
            return;
        }
        running = false;
        System.out.println("[SERVER] Iniciant apagada ordenada...");

        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("[SERVER] Error tancant ServerSocket: " + e.getMessage());
        }
    }

    private void cleanup() {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(3, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        broadcaster.close();
        System.out.println("[SERVER] Servidor NetMonitor aturat correctament.");
    }

    public static void main(String[] args) {
        try {
            TcpServer server = new TcpServer();
            server.start();
        } catch (SocketException e) {
            System.err.println("[SERVER] No s'ha pogut obrir el socket UDP 6000: " + e.getMessage());
        }
    }
}