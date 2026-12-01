package server;

import com.google.gson.Gson;
import dataaccess.*;
import dataaccess.sql.DatabaseManager;
import dataaccess.sql.SqlAuthDataAccess;
import dataaccess.sql.SqlGameDataAccess;
import dataaccess.sql.SqlUserDataAccess;
import io.javalin.*;
import io.javalin.http.Context;
import model.*;
import org.jetbrains.annotations.NotNull;
import service.AuthService;
import service.GameService;
import service.UserService;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import static dataaccess.sql.DatabaseManager.createDatabase;

public class Server {
    private final UserService userService;
    private final Javalin javalin;
    private final GameService gameService;
    private final WebSocketHandler webSocketHandler;
    SqlUserDataAccess sqlUserDA = new SqlUserDataAccess();
    SqlAuthDataAccess sqlAuth = new SqlAuthDataAccess();
    SqlGameDataAccess sqlGame = new SqlGameDataAccess();

    AuthService authService = new AuthService(sqlAuth);

    public Server() {
        GameService gameService = new GameService(sqlGame, authService);
        UserService userService = new UserService(sqlUserDA, authService);
        this.userService = userService;
        this.gameService = gameService;
        createDatabase();
        DatabaseManager.createDatabase();
        webSocketHandler = new WebSocketHandler(new ConnectionManager(), sqlAuth, sqlGame);
        javalin = Javalin.create(config -> config.staticFiles.add("web"));
            javalin.exception(Exception.class, this::exceptionHandler);
            javalin.delete("/db", this::clearDb);
            javalin.post("/user", this::register);
            javalin.post("/session",this::login);
            javalin.delete("/session",this::logout);
            javalin.get("/game",this::listGames);
            javalin.post("/game",this::createGame);
            javalin.put("/game",this::joinGame);
            javalin.ws("/ws", ws -> {
            ws.onConnect(webSocketHandler);
            ws.onMessage(webSocketHandler);
            ws.onClose(webSocketHandler);
        });

    }

    private void exceptionHandler(Exception e, Context ctx){
        var body = new Gson().toJson(Map.of("message", String.format("Error: %s",
                e.getMessage()), "success", false));
        ctx.status(500);
        ctx.json(body);
    }

    private void clearDb(@NotNull Context ctx){
        userService.clearRequest();
        gameService.clearRequest();
        ctx.status(200);
        ctx.result();
    }

    public void joinGame(@NotNull Context ctx){
        String authToken = ctx.header("authorization");
        if (!sqlAuth.authTaken(authToken)){
            ctx.status(401);
            ctx.result("{\"message\": \"Error: unauthorized\"}");
            return;
        }
        var gameRequest = new Gson().fromJson(ctx.body(), GameRequest.class);
        if(gameRequest.playerColor() == null || gameRequest.gameID() == 0){
            ctx.status(400);
            ctx.result("{\"message\": \"Error: bad request\"}");
            return;
        }
        try {
            gameService.joinGameRequest(gameRequest, authToken);
            ctx.status(200);
            ctx.result();
        }
        catch(UnauthorizedException e){
            ctx.status(401);
            ctx.result("{\"message\": \"Error: unauthorized\"}");
        }
        catch(AlreadyTakenException a){
            ctx.status(403);
            ctx.result("{\"message\": \"Error: bad request\"}");
        }
    }

    public void createGame(@NotNull Context ctx){
        String auth = ctx.header("authorization");
        var gameName = new Gson().fromJson(ctx.body(), GameName.class);
        if (auth == null || gameName.gameName() == null){
            ctx.status(400);
            ctx.result("{\"message\": \"Error: bad request\"}");
            return;
        }
        try {
            int id = gameService.createGameRequest(gameName.gameName(), auth);
            Map<String, Integer> gameID = new HashMap<>();
            gameID.put("gameID", id);
            ctx.status(200);
            ctx.result(new Gson().toJson(gameID));
        }
        catch(UnauthorizedException e){
            ctx.status(401);
            ctx.result("{\"message\": \"Error: unauthorized\"}");
        }
    }

    public void listGames(@NotNull Context ctx){
        String auth = ctx.header("authorization");
        try {
            Collection<GameData> games = gameService.listGames(auth);
            ctx.status(200);
            ctx.result(new Gson().toJson(Map.of("games", games)));
        }
        catch(UnauthorizedException e){
            ctx.status(401);
            ctx.result("{\"message\": \"Error: unauthorized\"}");
        }
        catch(DataAccessException e){
            ctx.status(500);
            ctx.result("{\"message\": \"Error: cannot access SQL table\"}");
        }
    }

    public void register(@NotNull Context ctx){
        var user = new Gson().fromJson(ctx.body(), UserData.class);
        if (user.username()==null || user.password() == null || user.email() == null){
            ctx.status(400);
            ctx.result("{\"message\": \"Error: bad request\"}");
            return;
        }
        try{
            AuthData authData = userService.registerRequest(user);
            ctx.status(200);
            ctx.result(new Gson().toJson(authData));
        }
        catch(AlreadyTakenException e){
        ctx.status(403);
        ctx.result("{\"message\": \"Error: already taken\"}");
        }
        catch(DataAccessException e){
            ctx.status(500);
            ctx.result("{\"message\": \"Error: failed to get connection\"}");
        }

    }

    public void login(@NotNull Context ctx){
        var user = new Gson().fromJson(ctx.body(), UserData.class);
        if (user.username()==null || user.password() == null){
            ctx.status(400);
            ctx.result("{\"message\": \"Error: bad request\"}");
            return;
        }
        try {
            AuthData authData = userService.loginRequest(user);
            ctx.status(200);
            ctx.result(new Gson().toJson(authData));
        }
        catch(UnauthorizedException e){
            ctx.status(401);
            ctx.result("{\"message\": \"Error: unauthorized\"}");
        }
        catch(DataAccessException e){
            ctx.status(500);
            ctx.result("{\"message\": \"Error: failed to get connection\"}");
        }
    }

    public void logout(@NotNull Context ctx){
        String auth = ctx.header("authorization");
        if (auth == null){
            ctx.status(400);
            ctx.result("{\"message\": \"Error: bad request\"}");
            return;
        }
        try {
            userService.logoutRequest(auth);
            ctx.status(200);
            ctx.result();
        }
        catch(UnauthorizedException e){
            ctx.status(401);
            ctx.result("{\"message\": \"Error: unauthorized\"}");
        }
        catch(DataAccessException e){
            ctx.status(500);
            ctx.result("{\"message\": \"Error: failed to get connection\"}");
        }
    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }
}
