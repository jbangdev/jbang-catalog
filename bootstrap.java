///usr/bin/env true; exec jbang "$0" "$@"
//JAVA 11+ 
//DESCRIPTION Bootstrap a jbang script to make it self-contained.

import static java.lang.System.*;
import static java.nio.file.Files.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class bootstrap {

    public static void main(String... args) {
        if(args.length != 1) {
            err.println("Usage: jbang bootstrap.java <jbang script>");
            exit(1);
        }

        var path = Path.of(args[0]);

        if(notExists(path)) {
            err.println("File " + path + " does not exist");
            exit(1);
        }

        List<String> lines = null;

        try {
            lines = Files.readAllLines(path);
        } catch(IOException e) {
            err.println("Could not read from " + path);
            exit(1);
        }

        // `exec` makes the script's process become jbang (and then java), so signals
        // sent to it reach java instead of a waiting shell.
        // See https://github.com/jbangdev/jbang/issues/2351
        String header = "///usr/bin/env true; command -v jbang >/dev/null 2>&1 || { echo \"Bootstrapping JBang...\" >&2; curl -Ls https://sh.jbang.dev | bash -s - app setup --quiet; export PATH=\"$HOME/.jbang/bin:$PATH\"; }; exec jbang \"$0\" \"$@\"";

        if (lines.size() > 0 && isJBangHeader(lines.get(0))) {
            lines.set(0, header);
        } else {
            lines.add(0, header);
        }

        try { 
            write(path, lines, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch(IOException e) {
            err.println("Could not write to " + path);
            exit(1);
        }

    }

    // Any of the JBang script headers, so they get replaced instead of stacked:
    //   ///usr/bin/env jbang "$0" "$@" ; exit $?           (older header)
    //   ///usr/bin/env true; exec jbang "$0" "$@"          (exec header)
    //   ///usr/bin/env bash -c '... exec jbang ...' ...    (older bootstrap header)
    //   ///usr/bin/env true; command -v jbang ... exec jbang "$0" "$@"  (bootstrap header)
    static boolean isJBangHeader(String line) {
        return line.startsWith("///usr/bin/env ") && line.contains("jbang");
    }
}
