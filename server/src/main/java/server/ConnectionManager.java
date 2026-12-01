package server;

import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private final Map<Connection, String> visitors = new ConcurrentHashMap<>();

    public void add(Connection connection, String visitorName) {
        visitors.put(connection, visitorName);
    }

    /**
     * @return the visitor's name, or null if the connection never entered
     */
    public String remove(Connection connection) {
        return visitors.remove(connection);
    }

    public void tellRoot(Connection connection, ServerMessage message){
        if (!connection.isOpen()) {
            visitors.remove(connection);
        }
        try {
            connection.send(message.toJson());
        } catch (IOException ex) {
            visitors.remove(connection);
        }
    }

    public void broadcastAll(ServerMessage message) {
        broadcastAll(null, message);
    }

    public void broadcastAll(Connection excludeConnection, ServerMessage message) {
        String msg = message.toJson();
        for (Connection connection : visitors.keySet()) {
            if (connection.equals(excludeConnection)) {
                continue;
            }
            if (!connection.isOpen()) {
                visitors.remove(connection);
                continue;
            }
            try {
                connection.send(msg);
            } catch (IOException ex) {
                visitors.remove(connection);
            }
        }
    }
}
