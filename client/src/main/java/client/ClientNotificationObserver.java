package client;

import chess.ChessBoard;
import model.GameData;
import websocket.messages.LoadGameMessage;
import websocket.messages.Notification;
import websocket.messages.ServerMessage;

import static client.WhiteBoard.blackBoard;
import static client.WhiteBoard.whiteBoard;

public class ClientNotificationObserver implements NotificationObserver{

    private String username = "";
    private Runnable printNextLine;
    public ChessUI chessUI;

    public ClientNotificationObserver(Runnable printNextLine, ChessUI chessUI){
        //this.printNextLine = printNextLine;
        this.chessUI = chessUI;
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
            System.out.println();
            if(chessUI.currentColor.equalsIgnoreCase("white")){
                whiteBoard(board, null);
            }
            if(chessUI.currentColor.equalsIgnoreCase("black")){
                blackBoard(board, null);
            }
            chessUI.currentGame = gameData;
            chessUI.currentBoard = gameData.game().getBoard();

        }
        if(message.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION){
            Notification notice = (Notification)message;
            System.out.println(notice.message);
        }

    }
}
