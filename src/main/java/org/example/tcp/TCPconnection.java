package org.example.tcp;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

public class TCPconnection {

    private Socket socket;

    /** host name or ip-address */
    private final String host;

    /** port number */
    private final int port;

    /**  timeout for connection in milliseconds */
    private final int connectionTimeOutMs;

    /** full constructor */
    public TCPconnection (String host,
                          int port,
                          int connectionTimeOutMs) {
        this.host = host;
        this.port = port;
        this.connectionTimeOutMs = connectionTimeOutMs;
    }

    /** set connection */
    public void connect() throws IOException{
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), connectionTimeOutMs);
    }

    /** close connection */
    public void close() {
        if (socket != null && socket.isConnected()) {
            try {
                socket.close();
            } catch (IOException e) {
                // Connection is already closed. Do nothing.
            }
        }
    }

    /** returns true if socket is connected*/
    public boolean isConnected() {
        return socket != null && !socket.isClosed();
    }

    /** returns if socket is closed*/
    public boolean isClosed() {
        return socket != null && socket.isClosed();
    }

}
