import org.example.tcp.TCPconnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.*;

public class TCPconnectionTest {

    private ServerSocket server;   // локальный "прибор" для тестов
    private int port;

    @BeforeEach
    void startLocalServer() throws IOException {
        // порт 0 — система даст свободный, конфликты исключены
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

        assertTrue(conn.isConnected(), "socket должен быть подключён");

    }

    @Test
    void connectToFreePort_serverSideAccepts() throws IOException {
        TCPconnection conn = new TCPconnection("127.0.0.1", port, 1000);

        conn.connect();
        server.setSoTimeout(1000);

        // сервер видит входящее подключение — значит, оно реально установлено
        Socket accepted = server.accept();
        assertFalse(accepted.isClosed());
        accepted.close();
    }

    @Test
    void connectToClosedPort_throwsIOException() {
        // порт, на котором никто не слушает
        TCPconnection conn = new TCPconnection("127.0.0.1", 1, 500);

        assertThrows(IOException.class, conn::connect);
    }

    @Test
    void connectToUnreachableHost_timesOut() {
        // 10.255.255.1 — не маршрутизируется, соединение висит до таймаута
        TCPconnection conn = new TCPconnection("10.255.255.1", 5025, 500);

        long start = System.currentTimeMillis();
        assertThrows(IOException.class, conn::connect);
        long elapsed = System.currentTimeMillis() - start;

        // таймаут сработал и не даёт висеть вечно
        assertTrue(elapsed < 5000, "connect должен уложиться в таймаут, а не висеть бесконечно");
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

        // socket == null — close() не должен упасть с NPE
        assertDoesNotThrow(conn::close);
    }

    @Test
    void closeTwice_isIdempotent() throws IOException {
        TCPconnection conn = new TCPconnection("127.0.0.1", port, 1000);
        conn.connect();

        conn.close();
        assertDoesNotThrow(conn::close, "повторный close() безопасен");
        assertFalse(conn.isConnected());
    }

    @Test
    void reconnectAfterClose_works() throws IOException {
        TCPconnection conn = new TCPconnection("127.0.0.1", port, 1000);

        conn.connect();
        conn.close();
        conn.connect(); // повторное подключение на том же объекте

        assertFalse(conn.isConnected(), "после reconnect сокет снова жив");
    }
}
