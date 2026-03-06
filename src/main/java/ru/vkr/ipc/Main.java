package ru.vkr.ipc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class Main {

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || args.length > 2) {
            System.out.println("Usage:");
            System.out.println("  java -jar ipc2581-parser-0.1.0-jar-with-dependencies.jar <input.xml> [output.json]");
            System.out.println("  cat input.xml | java -jar ipc2581-parser-0.1.0-jar-with-dependencies.jar - [output.json]");
            System.exit(1);
        }

        String inputArg = args[0];
        Path output = args.length == 2 ? Path.of(args[1]) : Path.of("output.json");

        Ipc2581Parser parser = new Ipc2581Parser();
        Ipc2581Graph graph;

        try (InputStream in = "-".equals(inputArg)
                ? System.in
                : Files.newInputStream(Path.of(inputArg), StandardOpenOption.READ)) {
            graph = parser.parse(in);
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);

        Path outputParent = output.toAbsolutePath().getParent();
        if (outputParent != null) {
            Files.createDirectories(outputParent);
        }
        mapper.writeValue(output.toFile(), graph);

        System.out.println("Done");
        System.out.println("Components: " + graph.components.size());
        System.out.println("Nets: " + graph.nets.size());
        System.out.println("Component edges: " + graph.componentEdges.size());
        System.out.println("Output: " + output.toAbsolutePath());
    }
}
