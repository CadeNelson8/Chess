package client;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.Error;
import websocket.messages.LoadGameMessage;
import websocket.messages.Notification;
import websocket.messages.ServerMessage;

public class WebSocketFacade extends Endpoint{
    Session session;
    NotificationObserver notificationObserver;

    public WebSocketFacade(String url, NotificationObserver notificationObserver) throws ResponseException {
        try {
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");
            this.notificationObserver = notificationObserver;

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            // Set incoming message handler
            this.session.addMessageHandler(String.class, message -> {
                System.out.println(message);
                System.out.println("Message above here");
                ServerMessage notice = new Gson().fromJson(message, ServerMessage.class);
                notice = switch (notice.getServerMessageType()){
                    case LOAD_GAME ->  new Gson().fromJson(message, LoadGameMessage.class);
                    case ERROR -> new Gson().fromJson(message, Error.class);
                    case NOTIFICATION -> new Gson().fromJson(message, Notification.class);
                    default -> throw new RuntimeException("Invalid server message type");
                };
                notificationObserver.notify(notice);
            });
        } catch (DeploymentException | IOException | URISyntaxException ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    public void sendCommand(UserGameCommand command) throws IOException {
        if(session == null ){
            throw new IllegalStateException("websocket is not connected");
        }
        Gson gson = new Gson();
        String json = gson.toJson(command);
        session.getBasicRemote().sendText(json);
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {

    }
}
