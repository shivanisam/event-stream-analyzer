package com.eventstream;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

public final class EventStreamAnalyzer {
    private EventStreamAnalyzer() {
    }

    public static void main(String[] args) {
        int exitCode = run(args);
        if (exitCode != 0) System.exit(exitCode);
    }

    static int run(String[] args) {
        try {
            Arguments arguments = Arguments.parse(args);
            analyze(arguments);
            return 0;
        } catch (IllegalArgumentException | IOException exception) {
            System.err.println("Error: " + exception.getMessage());
            return 1;
        }
    }

    private static void analyze(Arguments arguments) throws IOException {
        InputFormat inputFormat = new KeyValueInputFormat();
        ClassificationService classification = ClassificationService.defaults();
        AggregationService aggregation = AggregationService.defaults();
        try (BufferedReader reader = Files.newBufferedReader(arguments.input(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                Optional<Map<String, String>> fields = inputFormat.parse(line);
                fields.flatMap(classification::classify).ifPresent(aggregation::accept);
            }
        }

        Files.createDirectories(arguments.outputDirectory());
        ResultWriter writer = new JsonResultWriter();
        for (Map.Entry<String, Map<String, Object>> output : aggregation.snapshots().entrySet()) {
            writer.write(arguments.outputDirectory().resolve(output.getKey() + writer.extension()), output.getValue());
        }
    }

    private record Arguments(Path input, Path outputDirectory) {
        static Arguments parse(String[] args) {
            Path input = null;
            Path outputDirectory = Path.of(".");
            boolean outputSpecified = false;
            for (int index = 0; index < args.length; index++) {
                String argument = args[index];
                if (!argument.equals("--file") && !argument.equals("--outdir")) {
                    throw new IllegalArgumentException("Unknown argument: " + argument);
                }
                if (index + 1 >= args.length || args[index + 1].startsWith("--")) {
                    throw new IllegalArgumentException("Missing value for " + argument);
                }
                Path value = Path.of(args[++index]);
                if (argument.equals("--file")) {
                    if (input != null) throw new IllegalArgumentException("--file may be specified only once");
                    input = value;
                } else {
                    if (outputSpecified) {
                        throw new IllegalArgumentException("--outdir may be specified only once");
                    }
                    outputDirectory = value;
                    outputSpecified = true;
                }
            }
            if (input == null) throw new IllegalArgumentException("Required argument --file <filename.txt> is missing");
            if (!Files.isRegularFile(input)) throw new IllegalArgumentException("Input file does not exist: " + input);
            return new Arguments(input, outputDirectory);
        }
    }
}
