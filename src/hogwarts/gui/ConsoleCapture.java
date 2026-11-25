package hogwarts.gui;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Copies everything written to System.out to a listener, line by line,
 * and still writes it to the original console stream.
 */
final class ConsoleCapture extends OutputStream {

    private final PrintStream original;
    private final Consumer<String> listener;
    private final ByteArrayOutputStream line = new ByteArrayOutputStream();

    private ConsoleCapture(PrintStream original, Consumer<String> listener) {
        this.original = original;
        this.listener = listener;
    }

    /**
     * Replaces System.out. Each complete line, with its line break, is sent
     * to the listener on the thread that printed it.
     */
    static void install(Consumer<String> listener) {
        PrintStream original = System.out;
        System.setOut(new PrintStream(new ConsoleCapture(original, listener),
                true, StandardCharsets.UTF_8));
    }

    @Override
    public synchronized void write(int b) {
        original.write(b);
        line.write(b);
        if (b == '\n') {
            sendLine();
        }
    }

    @Override
    public synchronized void flush() {
        original.flush();
    }

    private void sendLine() {
        String text = line.toString(StandardCharsets.UTF_8);
        line.reset();
        listener.accept(text);
    }
}
