package app.tenpowermenu;

import java.io.*;
import java.nio.charset.StandardCharsets;
import static app.tenpowermenu.RootCommand.Result.*;

public final class RootTest {
    private static final class FakeSu extends Process {
        final ByteArrayOutputStream input = new ByteArrayOutputStream();
        final boolean granted;
        final int status;
        FakeSu(boolean granted, int status) { this.granted = granted; this.status = status; }
        public OutputStream getOutputStream() { return input; }
        public InputStream getInputStream() {
            String output = granted ? "notice\nauthorized\n" : "denied\n";
            return new ByteArrayInputStream(output.getBytes(StandardCharsets.US_ASCII));
        }
        public InputStream getErrorStream() { return InputStream.nullInputStream(); }
        public int waitFor() { return status; }
        public int exitValue() { return status; }
        public void destroy() {}
    }

    private static void checkCommand(boolean before, boolean after, boolean granted, int status,
                                     RootCommand.Result expected) {
        FakeSu su = new FakeSu(granted, status);
        boolean[] started = {false};
        RootCommand.Result result = RootCommand.run("test-only",
                () -> started[0] ? after : before, script -> {
                    if (started[0] || !script.contains("read -r reply") || !script.endsWith("exec test-only"))
                        throw new AssertionError(script);
                    started[0] = true;
                    return su;
                });
        String sent = su.input.toString(StandardCharsets.US_ASCII);
        String want = before && after && granted ? "go\n" : "";
        if (started[0] != before || !want.equals(sent) || expected != result)
            throw new AssertionError("Expected " + expected + ", got " + result + ", sent " + sent);
    }

    public static void main(String[] args) {
        checkCommand(false, true, true, 0, CANCELLED);
        checkCommand(true, false, true, 0, CANCELLED);
        checkCommand(true, true, false, 1, DENIED);
        checkCommand(true, true, true, 1, FAILED);
        checkCommand(true, true, true, 0, COMPLETED);
        for (boolean granted : new boolean[]{true, false}) {
            for (boolean duringRotation : new boolean[]{true, false}) {
                RootCheck check = new RootCheck();
                check.attach(ok -> { throw new AssertionError("Old activity received result"); });
                check.detach();
                if (duringRotation) check.complete(granted);
                int[] calls = {0};
                check.attach(ok -> {
                    if (ok != granted) throw new AssertionError("Wrong result");
                    calls[0]++;
                });
                if (!duringRotation) check.complete(granted);
                check.detach();
                check.attach(ok -> { throw new AssertionError("Duplicate result"); });
                if (calls[0] != 1) throw new AssertionError("Missing result");
            }
        }
        System.out.println("Root cancellation, authorization and activity recreation passed");
    }
}
