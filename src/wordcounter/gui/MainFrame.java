package wordcounter.gui;

import wordcounter.WordCountResult;
import wordcounter.algorithms.SerialCPU;
import wordcounter.algorithms.ParallelCPU;
import wordcounter.algorithms.ParallelGPU;
import wordcounter.util.CSVExporter;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {

    private JTextField tfFilePath;
    private JTextField tfWord;
    private JButton btnBrowse, btnRun, btnRunSamples, btnExportCsv, btnClear;
    private JTable table;
    private ResultTableModel tableModel;
    private BarChartPanel chartPanel;
    private JLabel statusLabel;
    private JProgressBar progressBar;
    private JComboBox<String> cbChartMode;
    private JSpinner spRunCount;

    private static final Color HEADER_BG   = new Color(30, 60, 110);
    private static final Color HEADER_FG   = Color.WHITE;
    private static final Color ACCENT      = new Color(30, 100, 190);
    private static final Color ACCENT_HOV  = new Color(20, 80, 160);
    private static final Color BTN_SUCCESS = new Color(34, 139, 34);
    private static final Color BTN_WARN    = new Color(200, 90, 0);
    private static final Color PANEL_BG    = new Color(248, 249, 252);

    private String samplesDir;

    public MainFrame(String samplesDir) {
        this.samplesDir = samplesDir;
        setTitle("Análise Comparativa de Algoritmos Paralelos — Word Counter");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 700));

        buildUI();
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // =========================================================================
    // BUILD UI
    // =========================================================================

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(PANEL_BG);

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_BG);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel title = new JLabel("Word Counter — Análise de Desempenho: Serial · CPU Paralela · GPU (OpenCL)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(HEADER_FG);
        title.setIcon(null);
        header.add(title, BorderLayout.WEST);

        JLabel sub = new JLabel("Computação Paralela — AV3");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(new Color(180, 200, 230));
        header.add(sub, BorderLayout.EAST);

        return header;
    }

    private JSplitPane buildCenter() {
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildTopPanel(), buildBottomPanel());
        split.setDividerLocation(320);
        split.setResizeWeight(0.45);
        split.setBorder(null);
        return split;
    }

    private JPanel buildTopPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(PANEL_BG);
        p.setBorder(new EmptyBorder(12, 14, 6, 14));

        p.add(buildConfigPanel(), BorderLayout.NORTH);
        p.add(buildTablePanel(), BorderLayout.CENTER);

        return p;
    }

    private JPanel buildConfigPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(PANEL_BG);
        p.setBorder(titledBorder("Configuração"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.fill = GridBagConstraints.HORIZONTAL;

        // Row 0: file path
        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        p.add(label("Arquivo:"), c);

        tfFilePath = new JTextField(40);
        tfFilePath.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        c.gridx = 1; c.weightx = 1.0;
        p.add(tfFilePath, c);

        btnBrowse = makeButton("Procurar...", ACCENT, Color.WHITE);
        btnBrowse.addActionListener(e -> browseFile());
        c.gridx = 2; c.weightx = 0;
        p.add(btnBrowse, c);

        // Row 1: word + run count
        c.gridx = 0; c.gridy = 1; c.weightx = 0;
        p.add(label("Palavra:"), c);

        tfWord = new JTextField("the", 20);
        tfWord.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        c.gridx = 1; c.weightx = 0.5;
        p.add(tfWord, c);

        JPanel runCountPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        runCountPanel.setOpaque(false);
        runCountPanel.add(label("Execuções:"));
        spRunCount = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));
        ((JSpinner.DefaultEditor) spRunCount.getEditor()).getTextField().setColumns(3);
        runCountPanel.add(spRunCount);
        c.gridx = 2; c.weightx = 0;
        p.add(runCountPanel, c);

        // Row 2: buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnPanel.setOpaque(false);

        btnRun = makeButton("▶  Executar Arquivo", BTN_SUCCESS, Color.WHITE);
        btnRun.setToolTipText("Executa os 3 algoritmos no arquivo selecionado");
        btnRun.addActionListener(e -> runFile());

        btnRunSamples = makeButton("⚡  Executar Todas as Amostras", new Color(120, 60, 180), Color.WHITE);
        btnRunSamples.setToolTipText("Executa os 3 algoritmos em Don Quixote, Drácula e Moby Dick");
        btnRunSamples.addActionListener(e -> runAllSamples());

        btnClear = makeButton("✕  Limpar", new Color(180, 60, 60), Color.WHITE);
        btnClear.addActionListener(e -> clearResults());

        btnExportCsv = makeButton("⬇  Exportar CSV", BTN_WARN, Color.WHITE);
        btnExportCsv.addActionListener(e -> exportCsv());

        btnPanel.add(btnRun);
        btnPanel.add(btnRunSamples);
        btnPanel.add(btnClear);
        btnPanel.add(btnExportCsv);

        c.gridx = 0; c.gridy = 2; c.gridwidth = 3;
        p.add(btnPanel, c);
        c.gridwidth = 1;

        return p;
    }

    private JPanel buildTablePanel() {
        tableModel = new ResultTableModel();
        table = new JTable(tableModel);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setRowHeight(22);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(new Color(200, 220, 255));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(60, 90, 140));
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setReorderingAllowed(false);

        // Column widths
        int[] widths = {35, 180, 80, 110, 100, 80, 160};
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // Row striping renderer
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val,
                    boolean sel, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, val, sel, focus, row, col);
                if (!sel) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(240, 244, 252));
                }
                // Color-code method column
                if (col == 3 && val != null) {
                    String method = val.toString();
                    if (method.equals("SerialCPU"))   ((JLabel) c).setForeground(new Color(30, 90, 160));
                    else if (method.equals("ParallelCPU")) ((JLabel) c).setForeground(new Color(30, 140, 80));
                    else if (method.equals("ParallelGPU")) ((JLabel) c).setForeground(new Color(180, 90, 0));
                    else ((JLabel) c).setForeground(Color.BLACK);
                } else {
                    ((JLabel) c).setForeground(Color.BLACK);
                }
                return c;
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(200, 210, 230)));
        scroll.setPreferredSize(new Dimension(800, 140));

        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(PANEL_BG);
        p.setBorder(titledBorder("Resultados"));
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildBottomPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(PANEL_BG);
        p.setBorder(new EmptyBorder(6, 14, 10, 14));

        // Chart mode selector
        JPanel chartCtrl = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        chartCtrl.setOpaque(false);
        chartCtrl.add(label("Visualizar:"));
        cbChartMode = new JComboBox<>(new String[]{"Tempo de Execução (ms)", "Ocorrências Encontradas"});
        cbChartMode.addActionListener(e -> {
            BarChartPanel.ChartMode mode = cbChartMode.getSelectedIndex() == 0
                ? BarChartPanel.ChartMode.TEMPO : BarChartPanel.ChartMode.OCORRENCIAS;
            chartPanel.setMode(mode);
        });
        chartCtrl.add(cbChartMode);

        JButton btnRefreshChart = makeButton("↺ Atualizar Gráfico", ACCENT, Color.WHITE);
        btnRefreshChart.addActionListener(e -> refreshChart());
        chartCtrl.add(btnRefreshChart);

        p.add(chartCtrl, BorderLayout.NORTH);

        chartPanel = new BarChartPanel();
        JScrollPane chartScroll = new JScrollPane(chartPanel);
        chartScroll.setBorder(BorderFactory.createLineBorder(new Color(200, 210, 230)));
        p.add(chartScroll, BorderLayout.CENTER);

        return p;
    }

    private JPanel buildStatusBar() {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setBackground(new Color(230, 235, 245));
        p.setBorder(new EmptyBorder(4, 10, 4, 10));

        statusLabel = new JLabel("Pronto.");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        p.add(statusLabel, BorderLayout.WEST);

        progressBar = new JProgressBar();
        progressBar.setIndeterminate(false);
        progressBar.setVisible(false);
        progressBar.setPreferredSize(new Dimension(180, 14));
        p.add(progressBar, BorderLayout.EAST);

        return p;
    }

    // =========================================================================
    // ACTIONS
    // =========================================================================

    private void browseFile() {
        JFileChooser fc = new JFileChooser(samplesDir);
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Arquivos de texto (*.txt)", "txt"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            tfFilePath.setText(fc.getSelectedFile().getAbsolutePath());
        }
    }

    private void runFile() {
        String path = tfFilePath.getText().trim();
        if (path.isEmpty()) {
            showError("Selecione um arquivo antes de executar.");
            return;
        }
        if (!new File(path).exists()) {
            showError("Arquivo não encontrado: " + path);
            return;
        }
        String word = tfWord.getText().trim();
        if (word.isEmpty()) {
            showError("Informe a palavra a ser buscada.");
            return;
        }
        int runs = (int) spRunCount.getValue();
        runAsync(List.of(path), word, runs);
    }

    private void runAllSamples() {
        String word = tfWord.getText().trim();
        if (word.isEmpty()) {
            showError("Informe a palavra a ser buscada.");
            return;
        }
        File dir = new File(samplesDir);
        File[] txts = dir.listFiles(f -> f.getName().endsWith(".txt"));
        if (txts == null || txts.length == 0) {
            showError("Nenhum arquivo de amostra encontrado em: " + samplesDir);
            return;
        }
        List<String> paths = new ArrayList<>();
        for (File f : txts) paths.add(f.getAbsolutePath());
        paths.sort(String::compareTo);

        int runs = (int) spRunCount.getValue();
        runAsync(paths, word, runs);
    }

    private void runAsync(List<String> paths, String word, int runs) {
        setControlsEnabled(false);
        progressBar.setIndeterminate(true);
        progressBar.setVisible(true);
        setStatus("Executando análise... aguarde.");

        SwingWorker<List<WordCountResult>, WordCountResult> worker = new SwingWorker<>() {
            @Override
            protected List<WordCountResult> doInBackground() {
                List<WordCountResult> all = new ArrayList<>();
                for (String path : paths) {
                    for (int run = 0; run < runs; run++) {
                        // SerialCPU
                        try {
                            WordCountResult r = SerialCPU.count(path, word);
                            publish(r);
                            all.add(r);
                        } catch (Exception e) {
                            WordCountResult r = new WordCountResult("SerialCPU",
                                new File(path).getName(), word, e.getMessage());
                            publish(r); all.add(r);
                        }
                        // ParallelCPU
                        try {
                            WordCountResult r = ParallelCPU.count(path, word);
                            publish(r);
                            all.add(r);
                        } catch (Exception e) {
                            WordCountResult r = new WordCountResult("ParallelCPU",
                                new File(path).getName(), word, e.getMessage());
                            publish(r); all.add(r);
                        }
                        // ParallelGPU
                        try {
                            WordCountResult r = ParallelGPU.count(path, word);
                            publish(r);
                            all.add(r);
                        } catch (Exception e) {
                            WordCountResult r = new WordCountResult("ParallelGPU",
                                new File(path).getName(), word, e.getMessage());
                            publish(r); all.add(r);
                        }
                    }
                }
                return all;
            }

            @Override
            protected void process(List<WordCountResult> chunks) {
                for (WordCountResult r : chunks) {
                    tableModel.addResult(r);
                    setStatus(r.toString());
                }
            }

            @Override
            protected void done() {
                progressBar.setIndeterminate(false);
                progressBar.setVisible(false);
                setControlsEnabled(true);
                refreshChart();
                try {
                    List<WordCountResult> res = get();
                    setStatus(String.format("Concluído. %d execuções realizadas. Use '⬇ Exportar CSV' para salvar.", res.size()));
                } catch (Exception e) {
                    setStatus("Erro: " + e.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void refreshChart() {
        BarChartPanel.ChartMode mode = cbChartMode.getSelectedIndex() == 0
            ? BarChartPanel.ChartMode.TEMPO : BarChartPanel.ChartMode.OCORRENCIAS;
        chartPanel.setResults(tableModel.getResults(), mode);
    }

    private void clearResults() {
        tableModel.clear();
        chartPanel.setResults(List.of(), BarChartPanel.ChartMode.TEMPO);
        setStatus("Resultados limpos.");
    }

    private void exportCsv() {
        List<WordCountResult> results = tableModel.getResults();
        if (results.isEmpty()) {
            showError("Nenhum resultado para exportar.");
            return;
        }
        JFileChooser fc = new JFileChooser("resultados");
        fc.setDialogTitle("Salvar CSV em...");
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                String path = CSVExporter.export(results, fc.getSelectedFile().getAbsolutePath());
                JOptionPane.showMessageDialog(this,
                    "CSV exportado com sucesso:\n" + path,
                    "Exportação concluída", JOptionPane.INFORMATION_MESSAGE);
                setStatus("CSV salvo em: " + path);
            } catch (Exception e) {
                showError("Erro ao exportar CSV: " + e.getMessage());
            }
        }
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private void setControlsEnabled(boolean enabled) {
        btnRun.setEnabled(enabled);
        btnRunSamples.setEnabled(enabled);
        btnExportCsv.setEnabled(enabled);
        btnClear.setEnabled(enabled);
        btnBrowse.setEnabled(enabled);
        tfFilePath.setEnabled(enabled);
        tfWord.setEnabled(enabled);
        spRunCount.setEnabled(enabled);
    }

    private void setStatus(String msg) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(msg));
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Erro", JOptionPane.ERROR_MESSAGE);
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return l;
    }

    private static JButton makeButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2.setColor(bg.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(bg.brighter());
                } else {
                    g2.setColor(bg);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(fg);
        btn.setBackground(bg);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(6, 14, 6, 14));
        return btn;
    }

    private static TitledBorder titledBorder(String title) {
        TitledBorder b = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(190, 200, 220)),
            title,
            TitledBorder.LEFT, TitledBorder.TOP,
            new Font("Segoe UI", Font.BOLD, 12),
            new Color(50, 80, 140)
        );
        return b;
    }
}
