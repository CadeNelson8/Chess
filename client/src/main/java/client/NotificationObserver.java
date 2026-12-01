package client;

import websocket.messages.Notification;

public interface NotificationObserver {
        void notify(Notification notification);
}

