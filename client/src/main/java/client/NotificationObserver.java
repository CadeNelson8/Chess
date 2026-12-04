package client;

import websocket.messages.ServerMessage;

public interface NotificationObserver {
        void notify(ServerMessage message);
}

