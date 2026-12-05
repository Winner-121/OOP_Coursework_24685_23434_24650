package crepe.notification;

import crepe.exception.BusinessRuleException;

import java.io.PrintStream;

/** Prints messages to the console. */
public class ConsoleNotification implements Notification {
    private final PrintStream out;

    public ConsoleNotification() {
        this(System.out);
    }

    public ConsoleNotification(PrintStream out) {
        if (out == null) {
            throw new BusinessRuleException("Output stream cannot be null.");
        }
        this.out = out;
    }

    @Override
    public void send(String message) {
        if (message != null && !message.isBlank()) {
            out.println("[NOTIFICATION] " + message);
        }
    }
}
