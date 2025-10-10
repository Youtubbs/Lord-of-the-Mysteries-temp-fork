package net.swimmingtuna.lotm.events.NewEventLoop.EventManager;

import java.util.Objects;

public class FunctionsProvider {
    public static IFunction getByID(String id) {
        for (var obj : EFunctions.values()) {
            IFunction function = obj.get();
            if (function != null && Objects.equals(id, function.getID())) {
                return function;
            }
        }
        return null;
    }
}
