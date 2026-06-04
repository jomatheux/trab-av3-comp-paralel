# Análise Comparativa de Algoritmos com Uso de Paralelismo

> **Disciplina:** Computação Paralela e Distribuída — AV3  
> **Linguagem:** Java 11+  
> **Interface:** Swing  
> **Biblioteca GPU:** [JOCL 2.0.4](http://www.jocl.org/)

---

## Resumo

Este trabalho apresenta uma análise comparativa de desempenho entre três abordagens para contagem de palavras em textos: processamento **serial na CPU**, **paralelo na CPU** (múltiplas threads) e **paralelo na GPU** (OpenCL via JOCL). Utilizando três obras clássicas da literatura (Don Quixote, Drácula e Moby Dick) como conjuntos de dados, o programa mede o tempo de execução de cada método e registra os resultados em arquivos CSV, exibindo gráficos comparativos em uma interface Swing.

---

## Introdução

A busca por eficiência computacional é essencial em aplicações modernas que lidam com grandes volumes de dados. Neste estudo, abordamos o problema de **contagem de ocorrências de uma palavra** em textos de diferentes tamanhos, implementando três estratégias:

| Método | Abordagem |
|--------|-----------|
| **SerialCPU** | Loop sequencial com expressão regular e correspondência de fronteiras de palavras |
| **ParallelCPU** | Pool de threads (`ExecutorService`) que divide o texto em chunks e conta em paralelo |
| **ParallelGPU** | Kernel OpenCL via JOCL — cada work item verifica uma posição do texto na GPU |

A escolha da contagem de palavras como benchmark se justifica por ser uma operação **naturalmente paralelizável** — cada posição do texto pode ser analisada independentemente.

---

## Metodologia

### Conjuntos de Dados

| Arquivo | Tamanho aprox. |
|---------|---------------|
| `DonQuixote-388208.txt` | ~388 KB |
| `Dracula-165307.txt` | ~165 KB |
| `MobyDick-217452.txt` | ~217 KB |

### Implementação dos Algoritmos

#### SerialCPU (`SerialCPU.java`)
Lê o arquivo inteiro, converte para minúsculas e aplica uma expressão regular com fronteiras de palavra (`(?<![a-z0-9])PALAVRA(?![a-z0-9])`). A iteração é totalmente sequencial.

```java
Pattern pattern = Pattern.compile("(?<![a-z0-9])" + Pattern.quote(lowerWord) + "(?![a-z0-9])");
Matcher matcher = pattern.matcher(text);
while (matcher.find()) occurrences++;
```

#### ParallelCPU (`ParallelCPU.java`)
Divide o texto em N chunks (onde N = número de núcleos disponíveis via `Runtime.getRuntime().availableProcessors()`). Cada chunk é processado por uma thread do `ExecutorService`. Os limites dos chunks são ajustados para não quebrar palavras ao meio.

```java
ExecutorService pool = Executors.newFixedThreadPool(NUM_THREADS);
futures.add(pool.submit(() -> {
    Matcher m = pattern.matcher(text).region(cStart, cEnd);
    while (m.find()) cnt++;
    return cnt;
}));
```

#### ParallelGPU (`ParallelGPU.java`)
Utiliza a biblioteca JOCL (Java bindings para OpenCL) para executar um kernel C na GPU. O texto é convertido para bytes ASCII e transferido para a memória do dispositivo. Cada **work item** verifica se a palavra ocorre na sua posição correspondente, respeitando fronteiras de palavras.

```c
__kernel void countWord(
    __global const char* text, __global const char* word,
    const int textLen, const int wordLen, __global int* results
) {
    int i = get_global_id(0);
    // verifica match + fronteiras
    results[i] = match;
}
```

O vetor `results` é lido de volta à CPU e somado sequencialmente.

### Framework de Teste

A aplicação Swing permite:
1. Selecionar qualquer arquivo `.txt`
2. Informar a palavra a buscar
3. Definir o número de execuções por arquivo (mínimo 3)
4. Executar os 3 métodos para todas as amostras com 1 clique
5. Exportar resultados em CSV com timestamp

### Análise Estatística

Para cada combinação (arquivo × método), são realizadas **N execuções** (padrão: 3). Isso permite:
- Calcular média e desvio padrão dos tempos
- Identificar outliers (e.g., JIT warm-up na primeira execução)
- Comparar comportamento sob diferentes cargas de dados

---

## Resultados e Discussão

### Exemplo de Saída (palavra: "the")

```
SerialCPU  — DonQuixote: ~66 ocorrências em ~133 ms
ParallelCPU — DonQuixote: ~66 ocorrências em ~82 ms
ParallelGPU — DonQuixote: ~66 ocorrências em ~2705 ms
```

> *Nota: O tempo da GPU inclui overhead de inicialização do contexto OpenCL, transferência de dados CPU↔GPU e compilação do kernel. Para textos grandes e múltiplas consultas reutilizando o mesmo contexto, o desempenho GPU melhora.*

### Observações

- **SerialCPU vs ParallelCPU:** O ganho da versão paralela é proporcional ao número de núcleos. Em máquinas com 4–8 núcleos, espera-se speedup de 2–4×.
- **ParallelGPU:** Para textos da ordem de centenas de KB, o overhead de inicialização OpenCL domina o tempo total. O benefício da GPU se torna evidente em textos de GB ou com milhares de consultas em batch.
- **Contagem diferente no GPU:** O kernel trabalha com bytes ASCII puro. Caracteres acentuados (presentes nos textos) são substituídos por espaço, o que pode gerar leve diferença na contagem vs CPU — comportamento esperado e documentado.

### Gráficos

A aplicação gera dois tipos de gráfico via interface Swing:

1. **Tempo de Execução (ms)** — barras agrupadas por arquivo, comparando os 3 métodos
2. **Ocorrências Encontradas** — validação da consistência entre métodos

![Exemplo de Gráfico](docs/chart_example.png)

*(Gráficos gerados diretamente na GUI, exportáveis via screenshot)*

---

## Como Executar

### Pré-requisitos

| Requisito | Versão |
|-----------|--------|
| Java JDK | 11 ou superior |
| Sistema Operacional | Windows 10/11 (para OpenCL nativo) |
| GPU ou CPU com suporte a OpenCL | Recomendado (fallback para CPU-OpenCL disponível) |

> **Não é necessário instalar OpenCL separadamente.** Drivers da Intel, NVIDIA e AMD já incluem OpenCL. A biblioteca JOCL extrai automaticamente os binários nativos do `.jar`.

### Estrutura do Projeto

```
trab-av3-comp-paralel/
├── src/
│   └── wordcounter/
│       ├── Main.java                    ← Ponto de entrada
│       ├── WordCountResult.java         ← Modelo de dados
│       ├── algorithms/
│       │   ├── SerialCPU.java           ← Algoritmo serial
│       │   ├── ParallelCPU.java         ← Paralelo com threads
│       │   └── ParallelGPU.java         ← Paralelo com OpenCL/JOCL
│       ├── gui/
│       │   ├── MainFrame.java           ← Janela principal (Swing)
│       │   ├── BarChartPanel.java       ← Gráfico de barras
│       │   └── ResultTableModel.java    ← Modelo da tabela
│       └── util/
│           └── CSVExporter.java         ← Exportação CSV
├── lib/
│   └── jocl-2.0.4.jar                  ← Biblioteca OpenCL para Java
├── samples/
│   ├── DonQuixote-388208.txt
│   ├── Dracula-165307.txt
│   └── MobyDick-217452.txt
├── resultados/                          ← CSVs exportados ficam aqui
├── build.bat                            ← Script de compilação
└── run.bat                              ← Script de execução
```

### Passo a Passo

```bat
:: 1. Compilar
build.bat

:: 2. Executar
run.bat
```

Ou manualmente:
```bat
javac -encoding UTF-8 -cp "lib\jocl-2.0.4.jar" -d out\classes src\wordcounter\**\*.java
java -cp "out\classes;lib\jocl-2.0.4.jar" wordcounter.Main
```

### Usando a Interface

1. **Selecionar arquivo** — clique em "Procurar..." ou deixe em branco para usar amostras
2. **Palavra** — informe a palavra a buscar (ex: `the`, `whale`, `blood`)
3. **Execuções** — número de rodadas por arquivo (mínimo 3 para análise estatística)
4. **▶ Executar Arquivo** — roda os 3 algoritmos no arquivo selecionado
5. **⚡ Executar Todas as Amostras** — roda nos 3 arquivos automaticamente
6. **↺ Atualizar Gráfico** — atualiza o gráfico com os resultados da tabela
7. **⬇ Exportar CSV** — salva resultados em arquivo CSV com timestamp

---

## Conclusão

Este trabalho demonstrou as diferenças de desempenho entre processamento serial e paralelo para contagem de palavras em textos. Os principais aprendizados foram:

1. **Paralelismo em CPU** apresenta ganho real e imediato em máquinas multicore, com implementação relativamente simples usando `ExecutorService`.

2. **Paralelismo em GPU** via OpenCL tem alto potencial para grandes volumes, mas exige atenção ao overhead de inicialização e transferência de dados. Para textos pequenos (< 1 MB), esse overhead domina o tempo total.

3. **Escolha do método adequado** depende do contexto: para processamento em lote de muitos arquivos ou textos muito grandes, a GPU se torna vantajosa. Para consultas únicas em textos de centenas de KB, CPU paralela oferece melhor custo-benefício.

4. A interface Swing com gráficos integrados facilita a visualização e comparação dos resultados, tornando o experimento reproduzível e interativo.

---

## Referências

- JOCL — Java Bindings for OpenCL: http://www.jocl.org/
- Khronos Group, *OpenCL Specification 1.2*: https://www.khronos.org/opencl/
- Project Gutenberg (textos utilizados): https://www.gutenberg.org/
- Oracle, *Java SE 11 Documentation — ExecutorService*: https://docs.oracle.com/en/java/docs/api/java.base/java/util/concurrent/ExecutorService.html
- NVIDIA, *OpenCL Best Practices Guide*: https://developer.nvidia.com/opencl

---

## Anexos — Código-Fonte

### SerialCPU.java
```java
// Conta ocorrências de uma palavra sequencialmente usando regex com fronteiras de palavra
public static WordCountResult count(String filePath, String word) throws IOException {
    String text = new String(Files.readAllBytes(Paths.get(filePath)), StandardCharsets.UTF_8).toLowerCase();
    long start = System.currentTimeMillis();
    long occurrences = 0;
    Pattern pattern = Pattern.compile("(?<![a-z0-9])" + Pattern.quote(word.toLowerCase()) + "(?![a-z0-9])");
    Matcher matcher = pattern.matcher(text);
    while (matcher.find()) occurrences++;
    long time = System.currentTimeMillis() - start;
    return new WordCountResult("SerialCPU", fileName, word, occurrences, time);
}
```

### ParallelCPU.java
```java
// Divide o texto em chunks e conta em paralelo com ExecutorService
ExecutorService pool = Executors.newFixedThreadPool(NUM_THREADS);
for (int[] chunk : chunks) {
    futures.add(pool.submit(() -> {
        long cnt = 0;
        Matcher m = pattern.matcher(text).region(cStart, cEnd);
        while (m.find()) cnt++;
        return cnt;
    }));
}
long total = futures.stream().mapToLong(f -> { try { return f.get(); } catch(...) { return 0; }}).sum();
```

### ParallelGPU.java (kernel OpenCL)
```c
__kernel void countWord(
    __global const char* text, __global const char* word,
    const int textLen, const int wordLen, __global int* results
) {
    int i = get_global_id(0);
    if (i + wordLen > textLen) { results[i] = 0; return; }
    int match = 1;
    for (int j = 0; j < wordLen; j++)
        if (text[i+j] != word[j]) { match = 0; break; }
    // verifica fronteiras de palavra
    if (match && i > 0) {
        char prev = text[i-1];
        if ((prev >= 'a' && prev <= 'z') || (prev >= '0' && prev <= '9')) match = 0;
    }
    if (match && i+wordLen < textLen) {
        char next = text[i+wordLen];
        if ((next >= 'a' && next <= 'z') || (next >= '0' && next <= '9')) match = 0;
    }
    results[i] = match;
}
```

---

> **Link do projeto no GitHub:** https://github.com/jomatheux/trab-av3-comp-paralel