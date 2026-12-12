package core;

/**
 * A stack of whole numbers (place ids), last in, first out.
 * Built on an array; "top" is the number of items stored. Used by DFS.
 */
public class IntStack {
    private int[] data = new int[16];
    private int top;

    /** Put on top. O(1) (amortised). */
    public void push(int x) {
        if (top == data.length) {
            int[] bigger = new int[data.length * 2];
            for (int i = 0; i < top; i++) bigger[i] = data[i];
            data = bigger;
        }
        data[top++] = x;
    }

    /** Take from the top. Returns -1 if the stack is empty (ids are never negative). O(1). */
    public int pop() {
        if (top == 0) return -1;
        return data[--top];
    }

    public boolean isEmpty() { return top == 0; }
    public int size() { return top; }
}
