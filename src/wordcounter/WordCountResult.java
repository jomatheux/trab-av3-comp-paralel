package wordcounter;

public class WordCountResult {
    public final String method;
    public final String fileName;
    public final String word;
    public final long count;
    public final long timeMs;
    public final boolean success;
    public final String errorMessage;

    public WordCountResult(String method, String fileName, String word, long count, long timeMs) {
        this.method = method;
        this.fileName = fileName;
        this.word = word;
        this.count = count;
        this.timeMs = timeMs;
        this.success = true;
        this.errorMessage = null;
    }

    public WordCountResult(String method, String fileName, String word, String errorMessage) {
        this.method = method;
        this.fileName = fileName;
        this.word = word;
        this.count = -1;
        this.timeMs = -1;
        this.success = false;
        this.errorMessage = errorMessage;
    }

    @Override
    public String toString() {
        if (!success) return method + ": ERRO - " + errorMessage;
        return String.format("%s: %d ocorrências em %d ms", method, count, timeMs);
    }
}
