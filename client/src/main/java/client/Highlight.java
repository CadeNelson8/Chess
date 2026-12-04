package client;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import model.GameData;

import java.util.ArrayList;
import java.util.Collection;

import static client.WhiteBoard.blackBoard;
import static client.WhiteBoard.whiteBoard;

public class Highlight {
    public static void highlight(GameData gameData, String color, ChessPosition pos){
        ChessGame chessGame = gameData.game();
        Collection<ChessMove> validMoves = chessGame.validMoves(pos);
        Collection<ChessPosition> squares = new ArrayList<>();
        if(validMoves==null){
            if(color.equalsIgnoreCase("white")){
                whiteBoard(gameData.game().getBoard(), null);
            }
            else if(color.equalsIgnoreCase("black")){
                blackBoard(gameData.game().getBoard(), null);
            }
        }
        else{
            for (ChessMove move: validMoves){
                squares.add(move.getEndPosition());
            }
            if(color.equalsIgnoreCase("white")){
                whiteBoard(gameData.game().getBoard(), squares);
            }
            else if(color.equalsIgnoreCase("black")){
                blackBoard(gameData.game().getBoard(), squares);
            }
        }
    }
}
