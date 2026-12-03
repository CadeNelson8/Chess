package server;

import com.google.gson.Gson;
import dataaccess.DataAccessException;
import dataaccess.UnauthorizedException;
import dataaccess.sql.SqlAuthDataAccess;
import dataaccess.sql.SqlGameDataAccess;
import io.javalin.websocket.*;

import model.GameData;
import websocket.commands.UserGameCommand;
import websocket.messages.LoadGameMessage;
import websocket.messages.Notification;
import websocket.messages.ServerMessage;
import websocket.messages.Error;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private final ConnectionManager connections;
    private final SqlAuthDataAccess sqlAuthDataAccess;
    private final SqlGameDataAccess sqlGameDataAccess;

    public WebSocketHandler(ConnectionManager connections, SqlAuthDataAccess sqlAuthDataAccess, SqlGameDataAccess sqlGameDataAccess) {
        this.connections = connections;
        this.sqlAuthDataAccess = sqlAuthDataAccess;
        this.sqlGameDataAccess = sqlGameDataAccess;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
        //leave(new SessionConnection(ctx.session));
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        UserGameCommand action = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        var connection = new SessionConnection(ctx.session);
        switch (action.getCommandType()) {
            case CONNECT -> enter(action.getGameID(), action.getAuthToken(), connection);
            case MAKE_MOVE -> makeMove(action.getGameID(), connection);
            case RESIGN -> resign(action.getGameID(), action.getAuthToken(), connection);
            case LEAVE -> leave(connection);
        }
    }


    private void enter(Integer gameID, String authToken, Connection connection) {
        try{
            GameData game = sqlGameDataAccess.getGame(gameID);
            connections.add(connection, authToken);
            String user = sqlAuthDataAccess.getUsername(authToken);
            LoadGameMessage message = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game);
            connections.tellRoot(connection, message);
            String color = "";
            if(user.equalsIgnoreCase(game.whiteUsername())){
                color = "white";
            }
            else if(user.equalsIgnoreCase(game.blackUsername())){
                color = "black";
            }
            String words = user+" joined the game as "+color;
            Notification notice = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, words);
            connections.broadcastAll(connection, notice);

        }
        catch(Exception e){
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, "Error: Invalid game ID");
            connections.tellRoot(connection, message);
        }
    }

    public void makeMove(Integer gameID, Connection connection){
        try{
            GameData game = sqlGameDataAccess.getGame(gameID);


        }
        catch(Exception e){
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, "Error: Invalid game ID");
            connections.tellRoot(connection, message);
        }
    }

    public void resign(Integer gameID, String authToken, Connection connection){
        try{
            GameData gameData = sqlGameDataAccess.getGame(gameID);
            if(!gameData.game().isPlaying()){
                throw new RuntimeException();
            }
            gameData.game().setPlaying(false);
            sqlGameDataAccess.update(gameData);
            String user = sqlAuthDataAccess.getUsername(authToken);
            String words = user+" has resigned.";
            Notification notice = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, words);
            connections.broadcastAll(notice);
        }
        catch(RuntimeException f){
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, "Error: already resigned");
            connections.tellRoot(connection, message);
        }
        catch(Exception e) {
            System.out.println("catchall");
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, "Error: Invalid game ID");
            connections.tellRoot(connection, message);
        }

    }

    private void leave(Connection connection) {
        String visitorName = connections.remove(connection);
        if (visitorName != null) {
            var message = String.format("%s left the game", visitorName);
            var notification = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, message);
            connections.broadcastAll(notification);
        }
    }
}
