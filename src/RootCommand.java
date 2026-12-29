package app.tenpowermenu;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.BooleanSupplier;

final class RootCommand {
    enum Result { COMPLETED, FAILED, DENIED, CANCELLED }
    interface Launcher { Process start(String script) throws IOException; }

    // su may show its own permission dialog. Keep the command waiting for an
    // explicit go-ahead from this process after the UID check. EOF cancels it.
    static Result run(String command, BooleanSupplier allowed, Launcher launcher) {
        boolean granted = false;
        try {
            if (!allowed.getAsBoolean()) return Result.CANCELLED;
            Process p = launcher.start("[ \"$(/system/bin/id -u)\" = 0 ] || exit 1; "
                    + "echo authorized; read -r reply && [ \"$reply\" = go ] || exit 1; exec " + command);
            try (BufferedReader out = new BufferedReader(new InputStreamReader(p.getInputStream()));
                 OutputStream input = p.getOutputStream()) {
                String line;
                while ((line = out.readLine()) != null) {
                    if (!granted && "authorized".equals(line)) {
                        granted = true;
                        if (!allowed.getAsBoolean()) return Result.CANCELLED;
                        input.write("go\n".getBytes(StandardCharsets.US_ASCII));
                        input.flush();
                    }
                }
            }
            int status = p.waitFor();
            if (!granted) return Result.DENIED;
            return status == 0 ? Result.COMPLETED : Result.FAILED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.CANCELLED;
        } catch (IOException | SecurityException e) {
            return granted ? Result.FAILED : Result.DENIED;
        }
    }
}
