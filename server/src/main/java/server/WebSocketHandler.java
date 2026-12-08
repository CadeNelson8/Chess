package server;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import chess.InvalidMoveException;
import com.google.gson.Gson;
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

import java.awt.*;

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
            case MAKE_MOVE -> makeMove(action.getGameID(), action.getAuthToken(), connection, action.getMove());
            case RESIGN -> resign(action.getGameID(), action.getAuthToken(), connection);
            case LEAVE -> leave(action.getGameID(), action.getAuthToken(), connection);
        }
    }

    private void enter(Integer gameID, String authToken, Connection connection) {
        try{
            GameData game = sqlGameDataAccess.getGame(gameID);
            connections.add(connection, gameID);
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
            else{
                color = "an observer";
            }
            String words = user+" joined the game as "+color;
            Notification notice = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, words);
            connections.broadcastAll(connection, notice, gameID);
        }
        catch(Exception e){
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, "Error: Invalid game ID");
            connections.tellRoot(connection, message);
        }
    }

    public String translateMove(ChessPosition pos, String color){
        String col = "";
        if(color.equals("black")){
            switch(pos.getColumn()){
                case 1: col = "a";
                    break;
                case 2: col = "b";
                    break;
                case 3: col = "c";
                    break;
                case 4: col = "d";
                    break;
                case 5: col = "e";
                    break;
                case 6: col = "f";
                    break;
                case 7: col = "g";
                    break;
                case 8: col = "h";
                    break;
                default: return null;
            }
        }
        else if(color.equals("white")){
            switch(pos.getColumn()){
                case 8: col = "a";
                    break;
                case 7: col = "b";
                    break;
                case 6: col = "c";
                    break;
                case 5: col = "d";
                    break;
                case 4: col = "e";
                    break;
                case 3: col = "f";
                    break;
                case 2: col = "g";
                    break;
                case 1: col = "h";
                    break;
                default: return null;
            }
        }
        String row = String.valueOf(pos.getRow());
        return col+row;
    }

    public void checkNotice(GameData gameData, int gameID, String color){
        String user = "";
        if(color.equals("white")){
            user = gameData.whiteUsername();
        }
        else {
            user = gameData.blackUsername();
        }
        LoadGameMessage check = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData);
        connections.broadcastAll(check, gameID);
        Notification cn = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, user+" is in check");
        connections.broadcastAll(cn, gameID);
    }

    public void makeMove(Integer gameID, String authToken, Connection connection, ChessMove move){
        try{
            GameData gameData = sqlGameDataAccess.getGame(gameID);
            if(!gameData.game().isPlaying()){
                throw new RuntimeException();
            }
            String user = sqlAuthDataAccess.getUsername(authToken);
            if(!(user.equals(gameData.whiteUsername()) || user.equals(gameData.blackUsername()))){
                throw new UnauthorizedException("Observers cannot move");
            }
            ChessGame chessGame = gameData.game();
            ChessGame.TeamColor current = chessGame.getTeamTurn();
            if(user.equals(gameData.whiteUsername()) && current != ChessGame.TeamColor.WHITE){
                throw new UnauthorizedException("It is not your turn");
            }
            else if(user.equals(gameData.blackUsername()) && current != ChessGame.TeamColor.BLACK){
                throw new UnauthorizedException("It is not your turn");
            }
            chessGame.makeMove(move);
            if((chessGame.isInCheckmate(ChessGame.TeamColor.WHITE))||chessGame.isInCheckmate(ChessGame.TeamColor.WHITE)){
                LoadGameMessage message = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData);
                connections.broadcastAll(message, gameID);
                Notification notice = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, user + " is in checkmate. Game over");
                connections.broadcastAll(connection, notice, gameID);
                Notification n = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, user + " is in checkmate. Game over");
                connections.broadcastAll(n, gameID);
                gameData.game().setPlaying(false);
            }
            else if(chessGame.isInCheckHelper(ChessGame.TeamColor.WHITE, chessGame.getBoard())){
                checkNotice(gameData, gameID, "white");
            }
            else if(chessGame.isInCheckHelper(ChessGame.TeamColor.BLACK, chessGame.getBoard())){
                checkNotice(gameData, gameID, "black");
            }
            else{
                String start = "";
                String end = "";
                if(user.equals(gameData.whiteUsername())){
                    start = translateMove(move.getStartPosition(), "white");
                    end = translateMove(move.getEndPosition(), "white");
                }
                else{
                    start = translateMove(move.getStartPosition(), "black");
                    end = translateMove(move.getEndPosition(), "black");
                }

                String words = user+ " moved from "+start+" to "+end;
                sqlGameDataAccess.update(gameData);
                LoadGameMessage message = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData);
                connections.broadcastAll(message, gameID);
                Notification notice = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, words);
                connections.broadcastAll(connection, notice, gameID);
            }
        }
        catch(InvalidMoveException i){
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, i.getMessage());
            connections.tellRoot(connection, message);
        }
        catch(UnauthorizedException u){
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, u.getMessage());
            connections.tellRoot(connection, message);
        }
        catch(RuntimeException f){
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, "Error: already resigned");
            connections.tellRoot(connection, message);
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
            if(!(user.equals(gameData.whiteUsername()) || user.equals(gameData.blackUsername()))){
                throw new UnauthorizedException("Observers cannot resign");
            }
            String words = user+" has resigned.";

            Notification notice = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, words);
            connections.broadcastAll(notice, gameID);
        }
        catch(UnauthorizedException u){
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, u.getMessage());
            connections.tellRoot(connection, message);
        }
        catch(RuntimeException f){
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, "Error: already resigned");
            connections.tellRoot(connection, message);
        }
        catch(Exception e) {
            Error message = new Error(ServerMessage.ServerMessageType.ERROR, "Error: Invalid game ID");
            connections.tellRoot(connection, message);
        }
    }

    private void leave(Integer gameID, String authToken, Connection connection) {
        boolean visitorName = connections.remove(connection, gameID);
        if (visitorName) {
            String user = sqlAuthDataAccess.getUsername(authToken);
            var message = String.format("%s left the game", user);
            var notification = new Notification(ServerMessage.ServerMessageType.NOTIFICATION, message);
            connections.broadcastAll(notification, gameID);
            GameData gameData = sqlGameDataAccess.getGame(gameID);
            if(user.equalsIgnoreCase(gameData.whiteUsername())){
                gameData = new GameData(gameData.getID(), null, gameData.blackUsername(), gameData.gameName(), gameData.game());
            }
            else if(user.equalsIgnoreCase(gameData.blackUsername())){
                gameData = new GameData(gameData.getID(), gameData.whiteUsername(), null, gameData.gameName(), gameData.game());
            }
            sqlGameDataAccess.update(gameData);
        }
    }
}
