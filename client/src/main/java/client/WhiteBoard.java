package client;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;

public class WhiteBoard {

    public static void main(String[] args) {
        var out = new PrintStream(System.out, true, StandardCharsets.UTF_8);



    }

    public static void blackBoard(ChessBoard board, Collection<ChessPosition> squares){
        header(" hgfedcba ");
        rowWB(1, board, squares);
        rowBB(2, board, squares);
        rowWB(3, board, squares);
        rowBB(4, board, squares);
        rowWB(5, board, squares);
        rowBB(6, board, squares);
        rowWB(7, board, squares);
        rowBB(8, board, squares);
        header(" hgfedcba ");
    }

    public static void whiteBoard(ChessBoard board, Collection<ChessPosition> squares){
        header(" abcdefgh ");
        rowW(8, board, squares);
        rowB(7, board, squares);
        rowW(6, board, squares);
        rowB(5, board, squares);
        rowW(4, board, squares);
        rowB(3, board, squares);
        rowW(2, board, squares);
        rowB(1, board, squares);
        header(" abcdefgh ");
    }
    private static void rowWB(int i, ChessBoard board, Collection<ChessPosition> squares){
        edge(i);
        printWhiteSquare(i,8, board, squares);
        printBlackSquare(i,7, board, squares);
        printWhiteSquare(i,6, board, squares);
        printBlackSquare(i,5, board, squares);
        printWhiteSquare(i,4, board, squares);
        printBlackSquare(i,3, board, squares);
        printWhiteSquare(i,2, board, squares);
        printBlackSquare(i,1, board, squares);
        edge(i);
        System.out.println("\u001b[0m");
    }

    private static void rowBB(int i, ChessBoard board, Collection<ChessPosition> squares){
        edge(i);
        printBlackSquare(i,8, board, squares);
        printWhiteSquare(i,7, board, squares);
        printBlackSquare(i,6, board, squares);
        printWhiteSquare(i,5, board, squares);
        printBlackSquare(i,4, board, squares);
        printWhiteSquare(i,3, board, squares);
        printBlackSquare(i,2, board, squares);
        printWhiteSquare(i,1, board, squares);
        edge(i);
        System.out.println("\u001b[0m");
    }

    private static void rowW(int i, ChessBoard board, Collection<ChessPosition> squares){
        edge(i);
        printWhiteSquare(i,1, board, squares);
        printBlackSquare(i,2, board, squares);
        printWhiteSquare(i,3, board, squares);
        printBlackSquare(i,4, board, squares);
        printWhiteSquare(i,5, board, squares);
        printBlackSquare(i,6, board, squares);
        printWhiteSquare(i,7, board, squares);
        printBlackSquare(i,8, board, squares);
        edge(i);
        System.out.println("\u001b[0m");
    }

    private static void rowB(int i, ChessBoard board, Collection<ChessPosition> squares){
        edge(i);
        printBlackSquare(i,1, board, squares);
        printWhiteSquare(i,2, board, squares);
        printBlackSquare(i,3, board, squares);
        printWhiteSquare(i,4, board, squares);
        printBlackSquare(i,5, board, squares);
        printWhiteSquare(i,6, board, squares);
        printBlackSquare(i,7, board, squares);
        printWhiteSquare(i,8, board, squares);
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

    private static void printBlackSquare(int one, int two, ChessBoard board, Collection<ChessPosition> squares){
        String s = getString(one, two, board);
        ChessPosition pos = new ChessPosition(one, two);
        if(squares == null){
            System.out.print("\u001b[37;40m");
            System.out.printf(" %s ", s);
        }
        else if(squares.contains(pos)){
            System.out.print("\u001b[37;42m");
            System.out.printf(" %s ", s);
        }
        else{
            System.out.print("\u001b[37;40m");
            System.out.printf(" %s ", s);
        }
    }

    private static void printWhiteSquare(int one, int two, ChessBoard board, Collection<ChessPosition> squares){
        String s = getString(one, two, board);
        ChessPosition pos = new ChessPosition(one, two);
        if(squares == null){
            System.out.print("\u001b[30;47m");
            System.out.printf(" %s ", s);
        }
        else if(squares.contains(pos)){
            System.out.print("\u001b[37;42m");
            System.out.printf(" %s ", s);
        }
        else{
            System.out.print("\u001b[30;47m");
            System.out.printf(" %s ", s);
        }
    }
}
