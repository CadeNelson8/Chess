package client;

import websocket.messages.Notification;

public class ClientNotificationObserver implements NotificationObserver{

    private Runnable printNextLine;

    public ClientNotificationObserver(Runnable printNextLine){
        this.printNextLine = printNextLine;
    }


    @Override
    public void notify(Notification notification) {
        System.out.println(notification.message);
        this.printNextLine.run();
    }
}
