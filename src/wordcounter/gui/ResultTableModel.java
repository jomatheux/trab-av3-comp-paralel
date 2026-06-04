package wordcounter.gui;

import wordcounter.WordCountResult;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class ResultTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
        "#", "Arquivo", "Palavra", "Método", "Ocorrências", "Tempo (ms)", "Status"
    };

    private final List<WordCountResult> rows = new ArrayList<>();

    public void addResult(WordCountResult r) {
        rows.add(r);
        fireTableRowsInserted(rows.size() - 1, rows.size() - 1);
    }

    public void clear() {
        int size = rows.size();
        rows.clear();
        if (size > 0) fireTableRowsDeleted(0, size - 1);
    }

    public List<WordCountResult> getResults() {
        return new ArrayList<>(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int col) {
        return COLUMNS[col];
    }

    @Override
    public Object getValueAt(int row, int col) {
        WordCountResult r = rows.get(row);
        switch (col) {
            case 0: return row + 1;
            case 1: return r.fileName;
            case 2: return r.word;
            case 3: return r.method;
            case 4: return r.success ? r.count : "N/A";
            case 5: return r.success ? r.timeMs : "N/A";
            case 6: return r.success ? "✓" : "✗ " + r.errorMessage;
            default: return "";
        }
    }

    @Override
    public Class<?> getColumnClass(int col) {
        if (col == 0) return Integer.class;
        return String.class;
    }
}
