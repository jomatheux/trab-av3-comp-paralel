package wordcounter.gui;

import wordcounter.WordCountResult;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

public class BarChartPanel extends JPanel {

    public enum ChartMode { TEMPO, OCORRENCIAS }

    private List<WordCountResult> results = new ArrayList<>();
    private ChartMode mode = ChartMode.TEMPO;

    private static final Color COLOR_SERIAL  = new Color(70, 130, 180);
    private static final Color COLOR_PCPU    = new Color(60, 179, 113);
    private static final Color COLOR_PGPU    = new Color(255, 140, 0);
    private static final Color BG_COLOR      = new Color(245, 245, 250);
    private static final Color GRID_COLOR    = new Color(200, 200, 210);
    private static final Color TEXT_COLOR    = new Color(50, 50, 60);
    private static final Font  AXIS_FONT     = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font  TITLE_FONT    = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font  LEGEND_FONT   = new Font("Segoe UI", Font.PLAIN, 12);

    private static final String[] METHODS = {"SerialCPU", "ParallelCPU", "ParallelGPU"};

    public BarChartPanel() {
        setBackground(BG_COLOR);
        setPreferredSize(new Dimension(700, 400));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    }

    public void setResults(List<WordCountResult> results, ChartMode mode) {
        this.results = new ArrayList<>(results);
        this.mode = mode;
        repaint();
    }

    public void setMode(ChartMode mode) {
        this.mode = mode;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        g2.setFont(TITLE_FONT);
        g2.setColor(TEXT_COLOR);
        String title = mode == ChartMode.TEMPO
            ? "Comparativo de Tempo de Execução (ms)"
            : "Comparativo de Ocorrências Encontradas";
        FontMetrics titleFm = g2.getFontMetrics();
        g2.drawString(title, (w - titleFm.stringWidth(title)) / 2, 30);

        if (results.isEmpty()) {
            g2.setFont(AXIS_FONT);
            g2.setColor(Color.GRAY);
            String msg = "Nenhum resultado disponível. Execute uma análise primeiro.";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            return;
        }

        LinkedHashMap<String, Long[]> dataByFile = new LinkedHashMap<>();
        for (WordCountResult r : results) {
            if (!r.success) continue;
            dataByFile.putIfAbsent(r.fileName, new Long[]{-1L, -1L, -1L});
            Long[] vals = dataByFile.get(r.fileName);
            long val = mode == ChartMode.TEMPO ? r.timeMs : r.count;
            if (r.method.equals("SerialCPU"))   vals[0] = Math.max(vals[0] == -1 ? 0 : vals[0], val);
            if (r.method.equals("ParallelCPU")) vals[1] = Math.max(vals[1] == -1 ? 0 : vals[1], val);
            if (r.method.equals("ParallelGPU")) vals[2] = Math.max(vals[2] == -1 ? 0 : vals[2], val);
        }

        if (dataByFile.isEmpty()) {
            g2.setFont(AXIS_FONT);
            g2.setColor(Color.GRAY);
            g2.drawString("Sem dados válidos para exibir.", 20, h / 2);
            return;
        }

        int marginLeft = 80, marginRight = 30, marginTop = 50, marginBottom = 90;
        int chartW = w - marginLeft - marginRight;
        int chartH = h - marginTop - marginBottom;

        long maxVal = 1;
        for (Long[] vals : dataByFile.values()) {
            for (Long v : vals) {
                if (v != null && v > maxVal) maxVal = v;
            }
        }
        maxVal = (long)(maxVal * 1.15);

        g2.setFont(AXIS_FONT);
        g2.setColor(TEXT_COLOR);
        int gridLines = 5;
        for (int i = 0; i <= gridLines; i++) {
            long labelVal = maxVal * i / gridLines;
            int y = marginTop + chartH - (int)((double) labelVal / maxVal * chartH);
            g2.setColor(GRID_COLOR);
            g2.drawLine(marginLeft, y, marginLeft + chartW, y);
            g2.setColor(TEXT_COLOR);
            String label = labelVal >= 1000 ? String.format("%,d", labelVal) : String.valueOf(labelVal);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(label, marginLeft - fm.stringWidth(label) - 5, y + 4);
        }

        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        String yLabel = mode == ChartMode.TEMPO ? "Tempo (ms)" : "Ocorrências";
        AffineTransform origTransform = g2.getTransform();
        g2.rotate(-Math.PI / 2, 15, marginTop + chartH / 2);
        g2.drawString(yLabel, 15 - g2.getFontMetrics().stringWidth(yLabel) / 2, marginTop + chartH / 2);
        g2.setTransform(origTransform);

        int numFiles = dataByFile.size();
        int groupWidth = chartW / numFiles;
        int barPad = 4;
        int barWidth = Math.max(8, (groupWidth - barPad * 4) / 3);
        Color[] colors = {COLOR_SERIAL, COLOR_PCPU, COLOR_PGPU};

        int fileIdx = 0;
        g2.setFont(AXIS_FONT);
        for (Map.Entry<String, Long[]> entry : dataByFile.entrySet()) {
            int groupX = marginLeft + fileIdx * groupWidth;
            Long[] vals = entry.getValue();

            for (int mi = 0; mi < 3; mi++) {
                long val = (vals[mi] == null || vals[mi] < 0) ? 0 : vals[mi];
                int barH = (int)((double) val / maxVal * chartH);
                int bx = groupX + barPad + mi * (barWidth + barPad);
                int by = marginTop + chartH - barH;

                // Bar shadow
                g2.setColor(new Color(0, 0, 0, 30));
                g2.fillRoundRect(bx + 3, by + 3, barWidth, barH, 5, 5);

                // Bar
                g2.setColor(colors[mi]);
                g2.fillRoundRect(bx, by, barWidth, barH, 5, 5);

                // Border
                g2.setColor(colors[mi].darker());
                g2.drawRoundRect(bx, by, barWidth, barH, 5, 5);

                if (barH > 15) {
                    g2.setColor(TEXT_COLOR);
                    String valStr = val >= 1000 ? String.format("%,d", val) : String.valueOf(val);
                    FontMetrics fm = g2.getFontMetrics();
                    if (fm.stringWidth(valStr) <= barWidth) {
                        g2.drawString(valStr, bx + (barWidth - fm.stringWidth(valStr)) / 2, by - 3);
                    }
                }
            }

            String label = shortenFileName(entry.getKey());
            FontMetrics fm = g2.getFontMetrics();
            int labelX = groupX + groupWidth / 2 - fm.stringWidth(label) / 2;
            g2.setColor(TEXT_COLOR);
            g2.drawString(label, labelX, marginTop + chartH + 20);

            fileIdx++;
        }

        g2.setColor(TEXT_COLOR);
        g2.setStroke(new BasicStroke(2));
        g2.drawLine(marginLeft, marginTop, marginLeft, marginTop + chartH);
        g2.drawLine(marginLeft, marginTop + chartH, marginLeft + chartW, marginTop + chartH);
        g2.setStroke(new BasicStroke(1));

        drawLegend(g2, w, marginTop + chartH + 45);
    }

    private void drawLegend(Graphics2D g2, int w, int y) {
        Color[] colors = {COLOR_SERIAL, COLOR_PCPU, COLOR_PGPU};
        String[] labels = {"SerialCPU", "ParallelCPU", "ParallelGPU"};
        int legendW = 300;
        int startX = (w - legendW) / 2;
        g2.setFont(LEGEND_FONT);
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < 3; i++) {
            int lx = startX + i * 105;
            g2.setColor(colors[i]);
            g2.fillRoundRect(lx, y, 14, 14, 4, 4);
            g2.setColor(TEXT_COLOR);
            g2.drawString(labels[i], lx + 18, y + 12);
        }
    }

    private String shortenFileName(String name) {
        if (name.startsWith("DonQuixote")) return "Don Quixote";
        if (name.startsWith("Dracula")) return "Drácula";
        if (name.startsWith("MobyDick")) return "Moby Dick";
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, Math.min(dot, 12)) : name;
    }
}
