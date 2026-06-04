package wordcounter.util;

import wordcounter.WordCountResult;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CSVExporter {

    private static final String HEADER = "Arquivo,Palavra,Metodo,Ocorrencias,Tempo_ms,Status";

    public static String export(List<WordCountResult> results, String outputDir) throws IOException {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filePath = outputDir + File.separator + "resultados_" + timestamp + ".csv";

        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(filePath), StandardCharsets.UTF_8))) {
            pw.println(HEADER);
            for (WordCountResult r : results) {
                pw.printf("%s,%s,%s,%s,%s,%s%n",
                    escapeCsv(r.fileName),
                    escapeCsv(r.word),
                    escapeCsv(r.method),
                    r.success ? String.valueOf(r.count) : "N/A",
                    r.success ? String.valueOf(r.timeMs) : "N/A",
                    r.success ? "OK" : escapeCsv(r.errorMessage)
                );
            }
        }
        return filePath;
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
