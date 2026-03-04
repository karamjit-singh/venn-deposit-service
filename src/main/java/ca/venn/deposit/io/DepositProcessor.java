package ca.venn.deposit.io;

import ca.venn.deposit.dto.LoadRequest;
import ca.venn.deposit.dto.LoadResponse;
import ca.venn.deposit.service.LoadDepositService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

@Component
public class DepositProcessor implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DepositProcessor.class);

    private final ObjectMapper objectMapper;
    private final LoadDepositService loadDepositService;

    public DepositProcessor(ObjectMapper objectMapper, LoadDepositService loadDepositService) {
        this.objectMapper = objectMapper;
        this.loadDepositService = loadDepositService;
    }

    @Override
    public void run(String... args) throws Exception {

        Path inputPath = args.length > 0 ? Paths.get(args[0]) : Paths.get("input.txt");
        Path outputPath = args.length > 1 ? Paths.get(args[1]) : Paths.get("output.txt");

        if (!Files.exists(inputPath)) {
            logger.info("Input file '{}' not found. Skipping file processing.", inputPath.toAbsolutePath());
            return;
        }

        try (BufferedWriter writer = Files.newBufferedWriter(
                outputPath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        )) {
            processInput(inputPath, (OutputWriter) line -> {
                writer.write(line);
                writer.newLine();
            });
        }

        logger.info("Finished processing file. Output written to '{}'.", outputPath.toAbsolutePath());
    }

    private void processInput(Path inputPath, OutputWriter outputWriter) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(inputPath, StandardCharsets.UTF_8)) {
            String rawLine;
            long lineNumber = 0L;

            while ((rawLine = reader.readLine()) != null) {
                lineNumber++;
                String line = rawLine.trim();

                if (line.isEmpty()) {
                    continue;
                }

                try {
                    LoadRequest request = objectMapper.readValue(line, LoadRequest.class);
                    Optional<LoadResponse> decision = loadDepositService.process(request);

                    if (decision.isPresent()) {
                        outputWriter.write(objectMapper.writeValueAsString(decision.get()));
                    }
                } catch (Exception ex) {
                    logger.warn("Skipping invalid input at line {}: {}", lineNumber, ex.getMessage());
                }
            }
        }
    }
}
