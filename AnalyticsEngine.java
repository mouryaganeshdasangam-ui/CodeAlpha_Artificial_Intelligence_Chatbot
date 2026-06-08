import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * ============================================================
 * AnalyticsEngine.java — Data Science Analytics Tracker
 * ============================================================
 * Tracks every ML prediction made during the session and
 * generates a rich analytics report.
 *
 * Data Science Metrics Tracked:
 *  1. Intent frequency distribution (most common topics)
 *  2. Confidence score statistics (mean, min, max, stdev)
 *  3. ML vs rule-based fallback usage ratio
 *  4. NaiveBayes vs TF-IDF agreement rate (ensemble quality)
 *  5. Session timeline (predictions over time)
 *  6. Low-confidence queries (potential training gaps)
 *
 * Output:
 *  - Console report (printReport)
 *  - CSV export  (saveCSV) — for external analysis in Excel/Python
 * ============================================================
 */
public class AnalyticsEngine {

    // ── Prediction Record ────────────────────────────────────
    /** Immutable record of a single prediction event. */
    public static class Prediction {
        public final String input;
        public final String tfidfIntent;
        public final double tfidfConf;
        public final String nbIntent;
        public final double nbConf;
        public final String finalIntent;
        public final double finalConf;
        public final boolean usedML;       // false = fell back to rule-based
        public final boolean modelsAgree;  // TF-IDF and NB agreed
        public final String  timestamp;

        public Prediction(String input,
                          String tfidfIntent, double tfidfConf,
                          String nbIntent,    double nbConf,
                          String finalIntent, double finalConf,
                          boolean usedML) {
            this.input        = input;
            this.tfidfIntent  = tfidfIntent;
            this.tfidfConf    = tfidfConf;
            this.nbIntent     = nbIntent;
            this.nbConf       = nbConf;
            this.finalIntent  = finalIntent;
            this.finalConf    = finalConf;
            this.usedML       = usedML;
            this.modelsAgree  = tfidfIntent.equals(nbIntent);
            this.timestamp    = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        }
    }

    // ── Singleton ────────────────────────────────────────────
    private static final AnalyticsEngine INSTANCE = new AnalyticsEngine();
    public  static AnalyticsEngine get() { return INSTANCE; }
    private AnalyticsEngine() {}

    // ── State ────────────────────────────────────────────────
    private final List<Prediction> log = new ArrayList<>();

    // ── Public API ───────────────────────────────────────────

    /** Records a prediction event to the analytics log. */
    public void record(String input,
                       String tfidfIntent, double tfidfConf,
                       String nbIntent,    double nbConf,
                       String finalIntent, double finalConf,
                       boolean usedML) {
        log.add(new Prediction(input, tfidfIntent, tfidfConf,
                               nbIntent, nbConf, finalIntent, finalConf, usedML));
    }

    /** @return Unmodifiable view of the prediction log. */
    public List<Prediction> getLog() {
        return Collections.unmodifiableList(log);
    }

    /** @return Total number of predictions recorded. */
    public int totalPredictions() { return log.size(); }

    /**
     * Prints a full analytics report to stdout.
     * Shows all tracked data science metrics.
     */
    public void printReport() {
        if (log.isEmpty()) {
            System.out.println("[Analytics] No predictions recorded yet.");
            return;
        }

        System.out.println("\n╔══════════════════════════════════════════════════════╗");
        System.out.println("║         📊 CHINNI AI — ANALYTICS REPORT              ║");
        System.out.println("╚══════════════════════════════════════════════════════╝");

        // ── Confidence Statistics ──
        double[] confs = log.stream().mapToDouble(p -> p.finalConf).toArray();
        double mean  = mean(confs);
        double stdev = stdev(confs, mean);
        double min   = min(confs);
        double max   = max(confs);

        System.out.printf("%n  🎯 Confidence Statistics (%d predictions)%n", log.size());
        System.out.printf("     Mean:  %.1f%%   StdDev: %.1f%%%n", mean * 100, stdev * 100);
        System.out.printf("     Min:   %.1f%%   Max:    %.1f%%%n", min * 100, max * 100);

        // ── ML vs Rule-Based ──
        long mlUsed   = log.stream().filter(p -> p.usedML).count();
        long ruleUsed = log.size() - mlUsed;
        System.out.printf("%n  🤖 Classification Method%n");
        System.out.printf("     ML Engine:    %3d predictions (%.0f%%)%n",
            mlUsed,   100.0 * mlUsed   / log.size());
        System.out.printf("     Rule-based:   %3d predictions (%.0f%%)%n",
            ruleUsed, 100.0 * ruleUsed / log.size());

        // ── Ensemble Agreement ──
        long agreed = log.stream().filter(p -> p.modelsAgree).count();
        System.out.printf("%n  🔀 TF-IDF / Naive Bayes Agreement%n");
        System.out.printf("     Agreed: %d / %d  (%.0f%%)%n",
            agreed, log.size(), 100.0 * agreed / log.size());

        // ── Intent Distribution ──
        System.out.printf("%n  📈 Intent Distribution (top 8)%n");
        intentFrequency().entrySet().stream()
            .limit(8)
            .forEach(e -> {
                int   pct = (int)(100.0 * e.getValue() / log.size());
                String bar = "█".repeat(Math.max(1, pct / 5));
                System.out.printf("     %-14s %s %d%%%n", e.getKey(), bar, pct);
            });

        // ── Low-confidence Queries ──
        List<Prediction> lowConf = log.stream()
            .filter(p -> p.finalConf < 0.30)
            .collect(Collectors.toList());
        if (!lowConf.isEmpty()) {
            System.out.printf("%n  ⚠️  Low-confidence queries (< 30%%) — training gaps:%n");
            lowConf.stream().limit(5).forEach(p ->
                System.out.printf("     \"%s\" → %s (%.0f%%)%n",
                    truncate(p.input, 40), p.finalIntent, p.finalConf * 100));
        }

        System.out.println("\n══════════════════════════════════════════════════════\n");
    }

    /**
     * Exports the full prediction log to a CSV file for external analysis.
     * The CSV can be opened in Excel or analysed with Python/pandas.
     *
     * @param fileName Output CSV filename.
     */
    public void saveCSV(String fileName) {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(fileName))) {
            w.write("timestamp,input,tfidf_intent,tfidf_conf,nb_intent,nb_conf," +
                    "final_intent,final_conf,used_ml,models_agree");
            w.newLine();
            for (Prediction p : log) {
                w.write(String.format("%s,\"%s\",%s,%.4f,%s,%.4f,%s,%.4f,%b,%b",
                    p.timestamp,
                    p.input.replace("\"", "'"),
                    p.tfidfIntent, p.tfidfConf,
                    p.nbIntent,    p.nbConf,
                    p.finalIntent, p.finalConf,
                    p.usedML,      p.modelsAgree));
                w.newLine();
            }
            System.out.println("[Analytics] Saved " + log.size() + " records to " + fileName);
        } catch (IOException e) {
            System.err.println("[Analytics] CSV save failed: " + e.getMessage());
        }
    }

    // ── Private Helpers ──────────────────────────────────────

    /** Returns intent → count map, sorted descending by count. */
    private Map<String, Long> intentFrequency() {
        return log.stream()
            .collect(Collectors.groupingBy(p -> p.finalIntent, Collectors.counting()))
            .entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
            .collect(Collectors.toMap(
                Map.Entry::getKey, Map.Entry::getValue,
                (a, b) -> a, LinkedHashMap::new));
    }

    private double mean(double[] a) {
        double s = 0; for (double v : a) s += v; return s / a.length;
    }

    private double stdev(double[] a, double mean) {
        double s = 0; for (double v : a) s += (v - mean) * (v - mean);
        return Math.sqrt(s / a.length);
    }

    private double min(double[] a) {
        double m = a[0]; for (double v : a) if (v < m) m = v; return m;
    }

    private double max(double[] a) {
        double m = a[0]; for (double v : a) if (v > m) m = v; return m;
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
