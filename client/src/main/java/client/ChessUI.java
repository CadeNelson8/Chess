package client;


import chess.*;
import model.*;
import websocket.commands.UserGameCommand;
import java.io.IOException;
import java.util.Objects;
import java.util.Scanner;
import static client.Highlight.highlight;
import static client.WhiteBoard.blackBoard;
import static client.WhiteBoard.whiteBoard;

public class ChessUI {

    private final ServerFacade facade;
    private static boolean loggedIn = false;
    private static boolean observing = false;
    private ListGameResult games;
    private final WebSocketFacade wsFacade;
    private ClientNotificationObserver observer;
    ChessBoard currentBoard;
    String currentColor = "";
    GameData currentGame;
    AuthData authData;

    public ChessUI(String url){
        facade = new ServerFacade(url);
        observer = new ClientNotificationObserver(()->{
            if(loggedIn){
                System.out.printf("%n[LOGGED_IN] >>> ");
            }
            else{
                System.out.printf("%n[LOGGED_OUT] >>> ");
            }
        }, this);
        wsFacade = new WebSocketFacade(url, observer);
    }

    public void printGameList(ListGameResult entry){
        int i = 1;
        for(GameData game : entry.games()){
            System.out.println(i+") Name: "+game.gameName()
                    +" White username: "+game.whiteUsername()
                    +" Black username: "+game.blackUsername());
            i++;
        }
    }

    public boolean verifyList(String[] inputs){
        if(games==null){
            System.out.println("Please call list before joining a game");
            return false;
        }
        int gameIndex = -1;
        try {
            gameIndex = Integer.parseInt(inputs[1]) - 1;
        }
        catch(NumberFormatException e){
            System.out.println("Please enter a valid ID");
            return false;
        }
        if(0 > gameIndex || games.games().size() <= gameIndex){
            System.out.println("Please enter a valid game ID");
            return false;
        }
        return true;
    }

    public void joinGame(String[] inputs){
        try {
            GameRequest request = new GameRequest(null, 0);
            if(!verifyList(inputs)){
                return;
            }
            int gameIndex = -1;
            gameIndex = Integer.parseInt(inputs[1]) - 1;
            GameData progress = games.games().get(gameIndex);
            currentGame = progress;
            if(inputs[2].equalsIgnoreCase("black")){
                request = new GameRequest(Color.BLACK, progress.gameID());
                currentColor = "black";
            }
            else if(inputs[2].equalsIgnoreCase("white")){
                request = new GameRequest(Color.WHITE, progress.gameID());
                currentColor = "white";
            }
            ChessBoard board = progress.game().getBoard();
            facade.executeRequest(request, "put", "/game", false);
            authData = facade.getAuthData();
            UserGameCommand connect = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authData.authToken(), currentGame.gameID(), null);
            wsFacade.sendCommand(connect);
            currentBoard = board;
        }
        catch (ResponseException e){
            System.out.println(e.getMessage());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public ChessPosition convertToPosition(String colRow){
        if(colRow.length()!=2){
            return null;
        }
        char column = colRow.charAt(0);
        int col = 0;
        char rowChar = colRow.charAt(1);
        int row = Character.getNumericValue(rowChar);
        if(row<0 || row>8){
            return null;
        }
        switch(column){
            case 'a': col = 1;
                break;
            case 'b': col = 2;
                break;
            case 'c': col = 3;
                break;
            case 'd': col = 4;
                break;
            case 'e': col = 5;
                break;
            case 'f': col = 6;
                break;
            case 'g': col = 7;
                break;
            case 'h': col = 8;
                break;
            default: return null;
        }
        ChessPosition pos = new ChessPosition(row, col);
        return pos;
    }
    public void highlightEndpoint(String[] inputs){
        if(inputs[1].length()!=2){
            System.out.println("Invalid input");
        }
        else{
            ChessPosition pos = convertToPosition(inputs[1]);
            if(pos == null){
                System.out.println("Invalid input");
                return;
            }
            ChessPiece piece = currentBoard.getPiece(pos);
            if(piece == null){
                System.out.println("There is no piece at that location");
                return;
            }
            else if(currentColor.equals("black") || currentColor.equals("white")) {
                GameData temp = currentGame;
                highlight(currentGame, currentColor, pos);
                currentGame = temp;
                currentBoard = temp.game().getBoard();
            }
            else{
                System.out.println("you are not in a game");
            }
        }

    }

    public void moveEndpoint(String[] inputs) throws IOException {
        if(!(currentColor.equalsIgnoreCase("black") ||currentColor.equalsIgnoreCase("white"))){
            System.out.println("you are not in a game");
        }
        else{
            ChessPosition start = convertToPosition(inputs[1]);
            ChessPiece piece = currentBoard.getPiece(start);
            if(currentGame.game().getTeamTurn()== ChessGame.TeamColor.WHITE && piece.getTeamColor()!=ChessGame.TeamColor.WHITE){
                System.out.println("That is not your piece");
            }
            else if(currentGame.game().getTeamTurn()== ChessGame.TeamColor.BLACK && piece.getTeamColor()!=ChessGame.TeamColor.BLACK){
                System.out.println("That is not your piece");
            }
            ChessPosition end = convertToPosition(inputs[2]);
            ChessPiece.PieceType promote = null;
            promote = checkPromotion(start, end);
            if(start==null || end== null){
                System.out.println("Please enter a valid move");
            }

            ChessMove move = new ChessMove(start, end, promote);
            authData = facade.getAuthData();

            UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.MAKE_MOVE, authData.authToken(), currentGame.getID(), move);
            wsFacade.sendCommand(command);
            if(currentGame.game().getTeamTurn()== ChessGame.TeamColor.WHITE && currentColor!="white"){
                System.out.println("It is not your turn");
            }
            else if(currentGame.game().getTeamTurn()== ChessGame.TeamColor.BLACK && currentColor!="black"){
                System.out.println("It is not your turn");
            }
        }
    }

    public ChessPiece.PieceType checkPromotion(ChessPosition start, ChessPosition end){
        if (start == null || end == null) {
            return null;
        }
        if(currentBoard.getPiece(start).getPieceType() == ChessPiece.PieceType.PAWN){
            if((end.getRow()==8&&Objects.equals(currentColor, "white"))||(end.getRow()==1&&Objects.equals(currentColor, "black"))){
                Scanner scanner = new Scanner(System.in);
                System.out.println("What piece do you want to replace your pawn? (queen, bishop, knight, rook)");
                while(true){
                    String piece = scanner.nextLine().toLowerCase();
                    switch(piece){
                        case("queen"): return ChessPiece.PieceType.QUEEN;
                        case("bishop"): return ChessPiece.PieceType.BISHOP;
                        case("knight"): return ChessPiece.PieceType.KNIGHT;
                        case("rook"): return ChessPiece.PieceType.ROOK;
                        default: System.out.println("Invalid piece type");
                    }
                }
            }
        }
        return null;
    }

    public void observe(String[] inputs) throws IOException {
        if(!verifyList(inputs)){
            return;
        }
        int gameIndex = Integer.parseInt(inputs[1]) - 1;
        GameData progress = games.games().get(gameIndex);
        currentGame = progress;
        ChessBoard board = progress.game().getBoard();
        authData = facade.getAuthData();
        UserGameCommand connect = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authData.authToken(), currentGame.gameID(), null);
        wsFacade.sendCommand(connect);
        currentBoard = board;
        currentColor = "white";
        whiteBoard(currentBoard, null);
        observing = true;
    }

    public void leave() throws IOException {
        if(!(currentColor.equalsIgnoreCase("black") ||currentColor.equalsIgnoreCase("white"))){
            System.out.println("you are not in a game");
        }
        else{
            UserGameCommand leave = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authData.authToken(), currentGame.gameID(), null);
            wsFacade.sendCommand(leave);

            System.out.println("You left the game");

        }
    }

    public void loggedInProtocol(String[] inputs) throws IOException {
        if (inputs[0].equalsIgnoreCase("help") && inputs.length == 1){
            System.out.println("Commands: \n" +"create NAME - to start a new game\n"
                    +"list - see all games\n" +"join ID WHITE/BLACK - join a game\n"
                    +"observe ID - observe a game\n" +"logout - leave a game\n"
                    +"quit - leave the chess server\n"
                    +"leave - leave a game\n"
                    +"resign - forfiet a game\n"
                    +"help - display commands\n"
                    +"move a1 a2 - moves a chess piece from one position to another\n"
                    +"highlight a1 - highlights squares a piece can move to\n"
                    +"redraw - redraws the chess board");
        }
        else if (inputs[0].equalsIgnoreCase("highlight") && inputs.length == 2){
            highlightEndpoint(inputs);
        }
        else if (inputs[0].equalsIgnoreCase("move") && inputs.length == 3&& !observing){
            moveEndpoint(inputs);
        }
        else if (inputs[0].equalsIgnoreCase("redraw") && inputs.length == 1){
            if(currentColor.equals("black")){
                blackBoard(currentBoard, null);
            }
            else if(currentColor.equals("white")){
                whiteBoard(currentBoard, null);
            }
            else{
                System.out.println("you are not in a game");
            }
        }
        else if (inputs[0].equalsIgnoreCase("resign") && inputs.length == 1&& !observing){
            if(currentColor.equals("black") || currentColor.equals("white")){
                System.out.println("Are you sure? (yes/no)");
                Scanner scanner = new Scanner(System.in);
                if(scanner.nextLine().equalsIgnoreCase("yes")){
                    AuthData auth = facade.getAuthData();
                    UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.RESIGN, auth.authToken(), currentGame.getID(), null);
                    wsFacade.sendCommand(command);
                }
            }
            else{
                System.out.println("you are not in a game");
            }
        }
        else if (inputs[0].equalsIgnoreCase("create") && inputs.length == 2&& !observing){
            try {
                GameData user = new GameData(GameData.generateID(),null, null, inputs[1], null);
                facade.executeRequest(user, "post", "/game", false);
                System.out.println(user.gameName()+" created");
            }
            catch (ResponseException e){
                System.out.println(e.getMessage());
            }
        }
        else if (inputs[0].equalsIgnoreCase("list") && inputs.length == 1){
            try {
                games = facade.executeRequest(null, "get", "/game", false);
                printGameList(games);

            } catch (ResponseException e) {
                System.out.println(e.getMessage());
            }
        }
        else if (inputs[0].equalsIgnoreCase("join") && inputs.length == 3&& !observing){
            joinGame(inputs);
        }
        else if (inputs[0].equalsIgnoreCase("observe") && inputs.length == 2){
            observe(inputs);
        }
        else if (inputs[0].equalsIgnoreCase("leave") && inputs.length == 1){
            leave();
        }
        else if (inputs[0].equalsIgnoreCase("logout") && inputs.length == 1){
            try {
                AuthData user = new AuthData(null, null);
                facade.executeRequest(user, "delete", "/session", true);
                UserGameCommand leave = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authData.authToken(), currentGame.gameID(), null);
                wsFacade.sendCommand(leave);
                if(currentGame!=null){
                    currentGame = null;
                }

                System.out.println("Logout successful");
                loggedIn = false;
                currentBoard = null;
                currentColor = "";
            } catch (ResponseException e) {
                System.out.println(e.getMessage());
            }
        }
        else{
            System.out.println("Please enter a valid input");
        }
    }

    public void loggedOutProtocol(String[] inputs){
        if (inputs[0].equalsIgnoreCase("help") && inputs.length == 1){
            System.out.println("Commands: \n"
                    +"register USERNAME PASSWORD EMAIL - to create an account\n"
                    +"login USERNAME PASSWORD - to play a game\n"
                    +"quit - to stop playing\n"
                    +"help - display commands");
        }
        else if (inputs[0].equalsIgnoreCase("register") && inputs.length == 4){
            try {
                UserData user = new UserData(inputs[1], inputs[2], inputs[3]);
                facade.executeRequest(user, "post", "/user", true);
                UserData log = new UserData(inputs[1], inputs[2], null);
                facade.executeRequest(log, "post", "/session", true);
                System.out.println("Welcome to chess, "+user.username()+"!");
                loggedIn = true;
            }
            catch (ResponseException e){
                System.out.println(e.getMessage());
            }
        }
        else if (inputs[0].equalsIgnoreCase("login") && inputs.length == 3){
            try {
                UserData user = new UserData(inputs[1], inputs[2], null);
                facade.executeRequest(user, "post", "/session", true);
                System.out.println("Enjoy your game, "+user.username()+"!");
                loggedIn = true;
                observer.setUsername(user.username());
            }
            catch (ResponseException e){
                System.out.println(e.getMessage());
            }
        }
        else{
            System.out.println("Please enter a valid input");
        }
    }

    public void run() throws ResponseException, IOException {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Welcome to 240 Chess. Type Help to get started");
        System.out.printf("%n[LOGGED_OUT] >>> ");
        while (true) {
            if (!scanner.hasNextLine()){ break;}
            String line = scanner.nextLine();
            var data = line.split(" ");
            if (data[0].equalsIgnoreCase("quit") && data.length == 1){
                break;
            }
            if(loggedIn) {
                loggedInProtocol(data);
            }
            else{
                loggedOutProtocol(data);
            }
            if(loggedIn){
                System.out.printf("%n[LOGGED_IN] >>> ");
            }
            else{
                System.out.printf("%n[LOGGED_OUT] >>> ");
            }
            //observer.notify(new Notification(ServerMessage.ServerMessageType.NOTIFICATION,"This is a text yay"));
        }
    }

}
