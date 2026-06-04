package wordcounter.algorithms;

import wordcounter.WordCountResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.regex.*;

public class ParallelCPU {

    private static final int NUM_THREADS = Runtime.getRuntime().availableProcessors();
    private static final int MIN_CHUNK = 20_000;

    public static WordCountResult count(String filePath, String word) throws IOException {
        byte[] bytes = Files.readAllBytes(Paths.get(filePath));
        String text = new String(bytes, StandardCharsets.UTF_8).toLowerCase();
        String lowerWord = word.toLowerCase().trim();

        long start = System.currentTimeMillis();

        int textLen = text.length();
        int chunkSize = Math.max(MIN_CHUNK, textLen / NUM_THREADS);
        List<int[]> chunks = new ArrayList<>();

        int pos = 0;
        while (pos < textLen) {
            int end = Math.min(pos + chunkSize, textLen);
            while (end < textLen && Character.isLetterOrDigit(text.charAt(end))) {
                end++;
            }
            chunks.add(new int[]{pos, end});
            pos = end;
        }

        ExecutorService pool = Executors.newFixedThreadPool(NUM_THREADS);
        List<Future<Long>> futures = new ArrayList<>();
        Pattern pattern = Pattern.compile("(?<![a-z0-9])" + Pattern.quote(lowerWord) + "(?![a-z0-9])");

        for (int[] chunk : chunks) {
            final int cStart = chunk[0];
            final int cEnd = chunk[1];
            futures.add(pool.submit(() -> {
                long cnt = 0;
                Matcher m = pattern.matcher(text).region(cStart, cEnd);
                while (m.find()) cnt++;
                return cnt;
            }));
        }

        long total = 0;
        for (Future<Long> f : futures) {
            try {
                total += f.get();
            } catch (InterruptedException | ExecutionException e) {
                Thread.currentThread().interrupt();
            }
        }
        pool.shutdown();

        long time = System.currentTimeMillis() - start;
        String fileName = Paths.get(filePath).getFileName().toString();
        return new WordCountResult("ParallelCPU", fileName, word, total, time);
    }
}
