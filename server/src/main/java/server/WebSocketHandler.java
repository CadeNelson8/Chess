package server;

import com.google.gson.Gson;
import io.javalin.websocket.*;

import websocket.messages.Notification;
import websocket.messages.Action;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private final ConnectionManager connections;

    public WebSocketHandler(ConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
        leave(new SessionConnection(ctx.session));
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        Action action = new Gson().fromJson(ctx.message(), Action.class);
        var connection = new SessionConnection(ctx.session);
        switch (action.type()) {
            case ENTER -> enter(action.visitorName(), connection);
            case EXIT -> leave(connection);
        }
    }

    private void enter(String visitorName, Connection connection) {
        connections.add(connection, visitorName);
        var message = String.format("% is in the game", visitorName);
        var notification = new Notification(Notification.Type.ARRIVAL, message);
        connections.broadcastAll(connection, notification);
    }

    private void leave(Connection connection) {
        String visitorName = connections.remove(connection);
        if (visitorName != null) {
            var message = String.format("%s left the shop", visitorName);
            var notification = new Notification(Notification.Type.DEPARTURE, message);
            connections.broadcastAll(notification);
        }
    }
}
