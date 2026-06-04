package wordcounter.algorithms;

import wordcounter.WordCountResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.regex.*;

public class SerialCPU {

    public static WordCountResult count(String filePath, String word) throws IOException {
        byte[] bytes = Files.readAllBytes(Paths.get(filePath));
        String text = new String(bytes, StandardCharsets.UTF_8).toLowerCase();
        String lowerWord = word.toLowerCase().trim();

        long start = System.currentTimeMillis();

        long occurrences = 0;
        Pattern pattern = Pattern.compile("(?<![a-z0-9])" + Pattern.quote(lowerWord) + "(?![a-z0-9])");
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            occurrences++;
        }

        long time = System.currentTimeMillis() - start;
        String fileName = Paths.get(filePath).getFileName().toString();
        return new WordCountResult("SerialCPU", fileName, word, occurrences, time);
    }
}
