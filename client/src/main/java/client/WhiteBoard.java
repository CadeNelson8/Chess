package client;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public class WhiteBoard {

    public static void main(String[] args) {
        var out = new PrintStream(System.out, true, StandardCharsets.UTF_8);



    }

    public static void blackBoard(ChessBoard board){
        header(" hgfedcba ");
        rowW(1, board);
        rowB(2, board);
        rowW(3, board);
        rowB(4, board);
        rowW(5, board);
        rowB(6, board);
        rowW(7, board);
        rowB(8, board);
        header(" hgfedcba ");
    }

    public static void whiteBoard(ChessBoard board){
        header(" abcdefgh ");
        rowW(8, board);
        rowB(7, board);
        rowW(6, board);
        rowB(5, board);
        rowW(4, board);
        rowB(3, board);
        rowW(2, board);
        rowB(1, board);
        header(" abcdefgh ");
    }

    private static void rowW(int i, ChessBoard board){
        edge(i);
        printWhiteSquare(i,1, board);
        printBlackSquare(i,2, board);
        printWhiteSquare(i,3, board);
        printBlackSquare(i,4, board);
        printWhiteSquare(i,5, board);
        printBlackSquare(i,6, board);
        printWhiteSquare(i,7, board);
        printBlackSquare(i,8, board);
        edge(i);
        System.out.println("\u001b[0m");
    }

    private static void rowB(int i, ChessBoard board){
        edge(i);
        printBlackSquare(i,1, board);
        printWhiteSquare(i,2, board);
        printBlackSquare(i,3, board);
        printWhiteSquare(i,4, board);
        printBlackSquare(i,5, board);
        printWhiteSquare(i,6, board);
        printBlackSquare(i,7, board);
        printWhiteSquare(i,8, board);
        edge(i);
        System.out.println("\u001b[0m");
    }

    private static void edge(int e){
        System.out.print("\u001b[30;107m");
        System.out.printf(" %s ", e);
    }

    private static void header(String s){
        System.out.print("\u001b[30;107m");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            System.out.printf(" %s ", c);
        }
        System.out.println("\u001b[0m");
    }

    private static String getString(int one, int two, ChessBoard board){
        //lowercase is white
        ChessPosition pos = new ChessPosition(one, two);
        String s = "";
        if(board.getPiece(pos) == null){
            s = " ";
            return s;
        }
        ChessPiece piece = new ChessPiece(board.getPiece(pos).getTeamColor(), board.getPiece(pos).getPieceType());
        switch(piece.getPieceType()){
            case ChessPiece.PieceType.ROOK:
                s = "r";
                break;
            case ChessPiece.PieceType.KNIGHT:
                s = "n";
                break;
            case ChessPiece.PieceType.BISHOP:
                s = "b";
                break;
            case ChessPiece.PieceType.KING:
                s = "k";
                break;
            case ChessPiece.PieceType.QUEEN:
                s = "q";
                break;
            case ChessPiece.PieceType.PAWN:
                s = "p";
                break;
        }
        if(piece.getTeamColor() == ChessGame.TeamColor.BLACK){
            s = s.toUpperCase();
        }
        return s;
    }

    private static void printBlackSquare(int one, int two, ChessBoard board){
        String s = getString(one, two, board);
        System.out.print("\u001b[37;40m");
        System.out.printf(" %s ", s);
    }

    private static void printWhiteSquare(int one, int two, ChessBoard board){
        String s = getString(one, two, board);
        System.out.print("\u001b[30;47m");
        System.out.printf(" %s ", s);
    }

}
