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
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, port), connectionTimeOutMs);
        this.socket = s;
    }

    /** close connection */
    public void close() {
        Socket s = socket;
        if (s != null && !s.isClosed()) {
            try {
                s.close();
            } catch (IOException e) {
                // socket is already closed. Do nothing.
            }
        }
    }

    /** returns if socket is alive*/
    public boolean isConnected() {
        return socket != null && socket.isConnected();
    }

}
