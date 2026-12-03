package crepe.cart;

/** Command pattern: an undoable change. */
public interface CustomizationCommand {
    void execute();

    void undo();

    String getDescription();
}
