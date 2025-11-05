package net.swimmingtuna.lotm.util.ClientData;

import java.util.List;

public class ClientProphecyData {
    private static List<Object> message;

    public static void setMessage(List<Object> newM) {
        message = newM;
    }

    public static List<Object> getMessage() {
        return message;
    }
}