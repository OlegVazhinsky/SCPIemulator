package org.example.tcp;

import org.example.tcp.TCPconnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.*;

public class TCPconnectionTest {

    /** Local server */
    private ServerSocket server;
    private int port;

    @BeforeEach
    void startLocalServer() throws IOException {
        /** Port 0 — the system will provide a free connection, conflicts are excluded */
        server = new ServerSocket(0);
        port = server.getLocalPort();
    }

    @AfterEach
    void stopLocalServer() throws IOException {
        server.close();
    }

    @Test
    void connectToFreePort_succeedsAndSocketIsConnected() throws IOException {
        TCPconnection conn = new TCPconnection("127.0.0.1", port, 1000);
        conn.connect();
        assertTrue(conn.isConnected(), "socket should be connected");
    }

    @Test
    void connectToFreePort_serverSideAccepts() throws IOException {
        TCPconnection conn = new TCPconnection("127.0.0.1", port, 1000);
        conn.connect();
        server.setSoTimeout(1000);
        /** The server sees the incoming connection — which means it is actually established */
        Socket accepted = server.accept();
        assertFalse(accepted.isClosed());
        accepted.close();
    }

    @Test
    void connectToClosedPort_throwsIOException() {
        /** The port where no one listens */
        TCPconnection conn = new TCPconnection("127.0.0.1", 1, 500);
        assertThrows(IOException.class, conn::connect);
    }

    @Test
    void connectToUnreachableHost_timesOut() {
        /** 10.255.255.1 — not routable, connection hangs until timeout */
        TCPconnection conn = new TCPconnection("10.255.255.1", 5025, 500);
        long start = System.currentTimeMillis();
        assertThrows(IOException.class, conn::connect);
        long elapsed = System.currentTimeMillis() - start;
        /** The timeout has been triggered and prevents it from hanging indefinitely */
        assertTrue(elapsed < 5000, "The connect operation must meet the timeout, not hang indefinitely");
    }

    @Test
    void closeAfterConnect_socketIsClosed() throws IOException {
        TCPconnection conn = new TCPconnection("127.0.0.1", port, 1000);
        conn.connect();
        conn.close();
        assertFalse(conn.isConnected());
    }

    @Test
    void closeBeforeConnect_doesNotThrow() {
        TCPconnection conn = new TCPconnection("127.0.0.1", port, 1000);
        /** Socket == null — close() should not throw an NPE */
        assertDoesNotThrow(conn::close);
    }

    @Test
    void closeTwice_isIdempotent() throws IOException {
        TCPconnection conn = new TCPconnection("127.0.0.1", port, 1000);
        conn.connect();
        conn.close();
        assertDoesNotThrow(conn::close, "Repeated close() is safe");
        assertFalse(conn.isConnected());
    }

    @Test
    void reconnectAfterClose_works() throws IOException {
        TCPconnection conn = new TCPconnection("127.0.0.1", port, 1000);
        conn.connect();
        conn.close();
        /** Reconnection at the same facility */
        conn.connect();
        assertTrue(conn.isConnected(), "After reconnecting, the socket is alive again");
    }
}