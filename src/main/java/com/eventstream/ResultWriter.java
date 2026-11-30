package com.eventstream;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

public interface ResultWriter {
    String extension();
    void write(Path path, Map<String, Object> result) throws IOException;
}
