package websocket.messages;

public class Error extends ServerMessage{
    String errorMessage;
    public Error(ServerMessageType type, String message){
        super(type);
        this.errorMessage = message;
    }
}
