package iofiles;

import java.nio.file.Path;

public class PathValidator {
    public static Path resolveSafe(Path baseDir, String relativeFile) {
        if (baseDir == null || relativeFile == null || relativeFile.isBlank()) {
            return null;
        }

        Path result = baseDir.resolve(relativeFile).normalize();
        Path base = baseDir.toAbsolutePath().normalize();
        return result.toAbsolutePath().normalize().startsWith(base) ? result : null;
    }

    public static void main(String[] args) {
        Path base = Path.of("workspace", "reports").toAbsolutePath();
        System.out.println(resolveSafe(base, "2026/q1.txt"));
        System.out.println(resolveSafe(base, "../../etc/passwd"));
    }
}
