import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ============================================================
 * NaiveBayesClassifier.java — Probabilistic ML Classifier
 * ============================================================
 * Implements Multinomial Naive Bayes with Laplace (add-one) smoothing.
 *
 * Algorithm:
 *   P(class | doc) ∝ P(class) × ∏ P(term | class)
 *
 * In log-space (to prevent float underflow):
 *   log P(class | doc) = log P(class) + Σ log P(term | class)
 *
 * Laplace smoothing prevents zero-probability for unseen terms:
 *   P(term | class) = (count(term, class) + α) / (N_class + α × |V|)
 *   where α = 1 (Laplace), N_class = total tokens in class, |V| = vocab size
 *
 * Why Naive Bayes complements TF-IDF:
 *  - TF-IDF + cosine = geometry-based similarity (good for longer phrases)
 *  - NB = probability theory-based  (good for sparse, short inputs)
 *  - Ensemble of both = higher overall accuracy
 * ============================================================
 */
public class NaiveBayesClassifier {

    // ── Fields ───────────────────────────────────────────────

    /** Number of training documents per class.  Class prior: log P(c). */
    private final Map<String, Integer> classCounts  = new HashMap<>();
    /** Term frequency per class: class → term → count. */
    private final Map<String, Map<String, Integer>> termCounts = new HashMap<>();
    /** Total tokens seen per class. */
    private final Map<String, Integer> classTokenCounts = new HashMap<>();
    /** Global vocabulary (all unique terms across all classes). */
    private final Map<String, Integer> vocabulary = new HashMap<>();
    /** Total training documents. */
    private int totalDocs = 0;

    // ── Training ─────────────────────────────────────────────

    /**
     * Trains the classifier from a corpus of labelled examples.
     * Each intent maps to a list of training phrases.
     *
     * @param trainingData Map of intent label → list of example phrase strings.
     */
    public void train(Map<String, String[]> trainingData) {
        classCounts.clear();
        termCounts.clear();
        classTokenCounts.clear();
        vocabulary.clear();
        totalDocs = 0;

        for (Map.Entry<String, String[]> entry : trainingData.entrySet()) {
            String   intent  = entry.getKey();
            String[] phrases = entry.getValue();

            classCounts.put(intent, phrases.length);
            totalDocs += phrases.length;
            termCounts.put(intent, new HashMap<>());
            classTokenCounts.put(intent, 0);

            for (String phrase : phrases) {
                // Use TextPreprocessor for consistent tokenisation
                List<String> tokens = TextPreprocessor.preprocess(phrase);
                for (String token : tokens) {
                    // Update term count for this class
                    termCounts.get(intent).merge(token, 1, Integer::sum);
                    // Update total tokens for this class
                    classTokenCounts.merge(intent, 1, Integer::sum);
                    // Update global vocabulary
                    vocabulary.merge(token, 1, Integer::sum);
                }
            }
        }
    }

    /**
     * Classifies a text string using Multinomial Naive Bayes.
     *
     * @param text Raw user input.
     * @return MLEngine.MLResult with the best intent and a normalised confidence score.
     */
    public MLEngine.MLResult classify(String text) {
        List<String> tokens = TextPreprocessor.preprocess(text);
        if (tokens.isEmpty()) return new MLEngine.MLResult("unknown", 0.0);

        int vocabSize = vocabulary.size();
        if (vocabSize == 0 || totalDocs == 0) return new MLEngine.MLResult("unknown", 0.0);

        String bestIntent   = "unknown";
        double bestLogScore = Double.NEGATIVE_INFINITY;
        List<double[]> allScores = new ArrayList<>();

        for (String intent : classCounts.keySet()) {
            // Log prior: log(count(class) / totalDocs)
            double logScore = Math.log((double) classCounts.get(intent) / totalDocs);

            int classTotal = classTokenCounts.getOrDefault(intent, 0);
            Map<String, Integer> intentTerms = termCounts.getOrDefault(intent, new HashMap<>());

            // Log likelihood: Σ log P(term | intent)
            for (String token : tokens) {
                int termCount = intentTerms.getOrDefault(token, 0);
                // Laplace smoothing: (count + 1) / (classTotal + |V|)
                double prob = (termCount + 1.0) / (classTotal + vocabSize);
                logScore += Math.log(prob);
            }

            allScores.add(new double[]{logScore});
            if (logScore > bestLogScore) {
                bestLogScore = logScore;
                bestIntent   = intent;
            }
        }

        // Convert log-score to a normalised confidence in [0, 1]
        // using softmax on log-scores for interpretable probability
        double confidence = softmaxMax(bestLogScore, allScores);
        return new MLEngine.MLResult(bestIntent, confidence);
    }

    /**
     * Applies softmax to the best log-score relative to all others.
     * Gives a confidence in [0, 1] where 1.0 = completely unambiguous.
     */
    private double softmaxMax(double bestLog, List<double[]> allLogs) {
        // Shift by max for numerical stability
        double sum = 0;
        for (double[] s : allLogs) sum += Math.exp(s[0] - bestLog);
        return 1.0 / sum;
    }

    /** @return Number of unique terms in the vocabulary. */
    public int getVocabularySize() { return vocabulary.size(); }

    /** @return Number of intent classes trained on. */
    public int getClassCount() { return classCounts.size(); }
}
