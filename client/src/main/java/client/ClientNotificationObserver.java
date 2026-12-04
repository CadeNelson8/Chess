package client;

import chess.ChessBoard;
import model.GameData;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

import static client.WhiteBoard.blackBoard;
import static client.WhiteBoard.whiteBoard;

public class ClientNotificationObserver implements NotificationObserver{

    private String username = "";
    private Runnable printNextLine;

    public ClientNotificationObserver(Runnable printNextLine){
        //this.printNextLine = printNextLine;
    }

    public void setUsername(String user){
        this.username = user;
    }


    @Override
    public void notify(ServerMessage message) {
        //System.out.println(notification.message);
        //this.printNextLine.run();
        if(message.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME){
            LoadGameMessage loading = (LoadGameMessage)message;
            GameData gameData = loading.getGame();
            ChessBoard board = gameData.game().getBoard();
            if(username.equalsIgnoreCase(gameData.whiteUsername())){
                whiteBoard(board);
            }
            if(username.equalsIgnoreCase(gameData.blackUsername())){
                blackBoard(board);
            }
        }
    }
}
