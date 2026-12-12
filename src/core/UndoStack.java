package core;

/**
 * A stack of UndoRecords built from linked nodes: the latest change is on top,
 * so undo always reverses the most recent change first.
 */
public class UndoStack {
    private UndoRecord top;

    void push(UndoRecord r) {
        r.next = top;
        top = r;
    }

    UndoRecord pop() {
        if (top == null) return null;
        UndoRecord r = top;
        top = top.next;
        r.next = null;
        return r;
    }

    boolean isEmpty() { return top == null; }
}
