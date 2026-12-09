package server;

import websocket.messages.Error;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private Map<Connection, Integer> visitors = new ConcurrentHashMap<>();

    public void add(Connection connection, Integer gameID) {
        visitors.put(connection, gameID);
    }

    /**
     * @return the visitor's name, or null if the connection never entered
     */
    public boolean remove(Connection connection, Integer gameID) {
        return visitors.remove(connection, gameID);
    }

    public void tellRoot(Connection connection, ServerMessage message){
        if (!connection.isOpen()) {
            visitors.remove(connection);
        }
        try {
            String msg = message.toJson();
            connection.send(msg);
        } catch (IOException ex) {
            visitors.remove(connection);
        }
    }

    public void broadcastAll(ServerMessage message, Integer gameID) {
        broadcastAll(null, message, gameID);
    }

    public void broadcastAll(Connection excludeConnection, ServerMessage message, Integer gameID) {
        String msg = message.toJson();
        for (Connection connection : visitors.keySet()) {
            if (connection.equals(excludeConnection)) {
                continue;
            }
            if (!Objects.equals(visitors.get(connection), gameID)) {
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
