package crepe.cart;

import crepe.exception.BusinessRuleException;

import java.util.ArrayDeque;
import java.util.Deque;

/** Runs commands and undoes the latest first. */
public class UndoManager {
    private final Deque<CustomizationCommand> history = new ArrayDeque<>();

    public void execute(CustomizationCommand cmd) {
        if (cmd == null) {
            throw new BusinessRuleException("Command cannot be null.");
        }
        cmd.execute();
        history.push(cmd);
    }

    public CustomizationCommand undo() {
        if (!canUndo()) {
            throw new BusinessRuleException("There are no customizations to undo for this item.");
        }
        CustomizationCommand cmd = history.pop();
        cmd.undo();
        return cmd;
    }

    public boolean canUndo() {
        return !history.isEmpty();
    }

    public int getHistorySize() {
        return history.size();
    }

    public void clear() {
        history.clear();
    }
}
