package com.eventstream;

import java.util.Map;
import java.util.Optional;

public interface InputFormat {
    Optional<Map<String, String>> parse(String line);
}
