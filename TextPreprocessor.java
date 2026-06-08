import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ============================================================
 * TextPreprocessor.java — NLP Preprocessing Pipeline
 * ============================================================
 * Implements a multi-stage text normalization pipeline:
 *
 *  Stage 1 — Contraction Expansion  (i'm → i am)
 *  Stage 2 — Lowercase + Punctuation strip
 *  Stage 3 — Stop Word Removal      (the, is, a, …)
 *  Stage 4 — Suffix Stemming        (running → run)
 *  Stage 5 — Synonym Normalization  (hi → hello)
 *
 * Why this improves ML accuracy:
 *  - Reduces vocabulary size → less data sparsity
 *  - Maps surface variants to the same canonical form
 *  - Removes noise words that carry no intent signal
 * ============================================================
 */
public class TextPreprocessor {

    // ── Contraction Map ──────────────────────────────────────
    /** Expands English contractions before tokenisation. */
    private static final Map<String, String> CONTRACTIONS = new HashMap<>();
    static {
        CONTRACTIONS.put("i'm",     "i am");
        CONTRACTIONS.put("i've",    "i have");
        CONTRACTIONS.put("i'll",    "i will");
        CONTRACTIONS.put("i'd",     "i would");
        CONTRACTIONS.put("you're",  "you are");
        CONTRACTIONS.put("you've",  "you have");
        CONTRACTIONS.put("you'll",  "you will");
        CONTRACTIONS.put("you'd",   "you would");
        CONTRACTIONS.put("he's",    "he is");
        CONTRACTIONS.put("she's",   "she is");
        CONTRACTIONS.put("it's",    "it is");
        CONTRACTIONS.put("that's",  "that is");
        CONTRACTIONS.put("what's",  "what is");
        CONTRACTIONS.put("where's", "where is");
        CONTRACTIONS.put("how's",   "how is");
        CONTRACTIONS.put("who's",   "who is");
        CONTRACTIONS.put("we're",   "we are");
        CONTRACTIONS.put("they're", "they are");
        CONTRACTIONS.put("can't",   "cannot");
        CONTRACTIONS.put("won't",   "will not");
        CONTRACTIONS.put("don't",   "do not");
        CONTRACTIONS.put("doesn't", "does not");
        CONTRACTIONS.put("didn't",  "did not");
        CONTRACTIONS.put("isn't",   "is not");
        CONTRACTIONS.put("aren't",  "are not");
        CONTRACTIONS.put("wasn't",  "was not");
        CONTRACTIONS.put("weren't", "were not");
        CONTRACTIONS.put("haven't", "have not");
        CONTRACTIONS.put("hasn't",  "has not");
        CONTRACTIONS.put("hadn't",  "had not");
        CONTRACTIONS.put("wouldn't","would not");
        CONTRACTIONS.put("couldn't","could not");
        CONTRACTIONS.put("shouldn't","should not");
        CONTRACTIONS.put("there's", "there is");
        CONTRACTIONS.put("here's",  "here is");
        CONTRACTIONS.put("let's",   "let us");
    }

    // ── Stop Words ───────────────────────────────────────────
    /**
     * Common English stop words that carry no intent signal.
     * Removing them reduces noise and improves TF-IDF discrimination.
     */
    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
        "a","an","the","is","are","was","were","be","been","being",
        "have","has","had","do","does","did","will","would","could",
        "should","may","might","shall","can","need","dare","ought",
        "and","but","or","nor","for","yet","so","although","because",
        "since","while","when","where","which","who","whom","that",
        "this","these","those","it","its","in","on","at","by","for",
        "with","about","against","between","into","through","during",
        "before","after","above","below","to","from","up","down","of",
        "off","over","under","again","then","once","here","there","why",
        "how","all","both","each","few","more","most","other","some",
        "such","no","not","only","own","same","than","too","very",
        "just","as","if","out","any","your","my","our","their","we",
        "they","you","he","she","i","me","him","her","us","them","em",
        "am","im","also","well","yes","ok","okay"
    ));

    // ── Synonym Map ──────────────────────────────────────────
    /**
     * Maps surface synonyms to a canonical form.
     * Runs AFTER stemming so stems are compared.
     */
    private static final Map<String, String> SYNONYMS = new HashMap<>();
    static {
        // Greetings
        SYNONYMS.put("hi",      "hello");
        SYNONYMS.put("hey",     "hello");
        SYNONYMS.put("hiya",    "hello");
        SYNONYMS.put("howdy",   "hello");
        SYNONYMS.put("yo",      "hello");
        SYNONYMS.put("sup",     "hello");
        // Farewells
        SYNONYMS.put("bye",     "goodbye");
        SYNONYMS.put("cya",     "goodbye");
        SYNONYMS.put("later",   "goodbye");
        SYNONYMS.put("farewell","goodbye");
        // AI synonyms
        SYNONYMS.put("ml",      "machine learning");
        SYNONYMS.put("nlp",     "natural language");
        SYNONYMS.put("dl",      "deep learning");
        SYNONYMS.put("nn",      "neural network");
        SYNONYMS.put("bot",     "chatbot");
        // Java synonyms
        SYNONYMS.put("oop",     "object oriented");
        SYNONYMS.put("jvm",     "java virtual");
        SYNONYMS.put("jdk",     "java development");
        // Emotion synonyms
        SYNONYMS.put("great",   "good");
        SYNONYMS.put("awesome", "good");
        SYNONYMS.put("terrible","bad");
        SYNONYMS.put("awful",   "bad");
        SYNONYMS.put("upset",   "sad");
        SYNONYMS.put("unhappy", "sad");
        SYNONYMS.put("glad",    "happy");
        SYNONYMS.put("joyful",  "happy");
        SYNONYMS.put("mad",     "angry");
        SYNONYMS.put("furious", "angry");
    }

    // ── Stemmer suffixes (longest-match, ordered) ────────────
    /**
     * Simple suffix-stripping stemmer.
     * Not as complete as Porter Stemmer but fast and zero-dependency.
     * Applies the first matching rule and stops.
     */
    private static final String[][] STEM_RULES = {
        {"ational", "ate"}, {"tional", "tion"}, {"enci",  "ence"},
        {"anci",  "ance"}, {"izer",   "ize"},  {"ising", "ise"},
        {"izing", "ize"},  {"ised",   "ise"},  {"ized",  "ize"},
        {"ation", "ate"},  {"ator",   "ate"},  {"alism", "al"},
        {"iveness","ive"}, {"fulness","ful"},  {"ousness","ous"},
        {"alism", "al"},   {"aliti",  "al"},   {"alness","al"},
        {"ously", "ous"},  {"ively",  "ive"},  {"ingness","ing"},
        {"ational","ate"}, {"ness",   ""},     {"ment",  ""},
        {"ments", ""},     {"less",   ""},     {"ness",  ""},
        {"ful",   ""},     {"ous",    ""},     {"ive",   ""},
        {"ing",   ""},     {"ings",   ""},     {"edly",  ""},
        {"edly",  ""},     {"ingly",  ""},     {"ly",    ""},
        {"ied",   "i"},    {"ies",    "i"},    {"ed",    ""},
        {"er",    ""},     {"ers",    ""},     {"est",   ""},
        {"ing",   ""},     {"ings",   ""},     {"es",    ""},
        {"s",     ""}
    };

    // ── Public API ───────────────────────────────────────────

    /**
     * Full preprocessing pipeline: expand → lowercase → stem → stop → synonym.
     * @param raw Raw user input string.
     * @return List of normalised, meaningful tokens.
     */
    public static List<String> preprocess(String raw) {
        String s = raw.toLowerCase().trim();
        s = expandContractions(s);
        s = s.replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();

        String[] words = s.split(" ");
        return Arrays.stream(words)
            .filter(w -> !w.isBlank() && w.length() > 1)
            .filter(w -> !STOP_WORDS.contains(w))
            .map(TextPreprocessor::stem)
            .map(w -> SYNONYMS.getOrDefault(w, w))
            .filter(w -> !w.isBlank())
            .collect(Collectors.toList());
    }

    /**
     * Like preprocess() but also returns stop words.
     * Used when full tokenisation is needed (e.g. TF-IDF over raw text).
     */
    public static List<String> tokenizeRaw(String raw) {
        String s = raw.toLowerCase().trim();
        s = expandContractions(s);
        s = s.replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
        return Arrays.stream(s.split(" "))
            .filter(w -> !w.isBlank())
            .collect(Collectors.toList());
    }

    /**
     * Applies contraction expansion to a string.
     * @param s Lowercased input string.
     * @return String with contractions replaced.
     */
    public static String expandContractions(String s) {
        for (Map.Entry<String, String> e : CONTRACTIONS.entrySet()) {
            s = s.replace(e.getKey(), e.getValue());
        }
        return s;
    }

    /**
     * Applies a simple suffix-stripping stemmer.
     * Only strips a suffix if the remaining stem is ≥ 3 characters.
     * @param word A single lowercase word.
     * @return The stemmed form.
     */
    public static String stem(String word) {
        if (word.length() <= 4) return word;
        for (String[] rule : STEM_RULES) {
            String suffix = rule[0];
            String replacement = rule[1];
            if (word.endsWith(suffix)) {
                String stem = word.substring(0, word.length() - suffix.length()) + replacement;
                if (stem.length() >= 3) return stem;
            }
        }
        return word;
    }

    /**
     * Checks whether a word is a stop word.
     * @param word Lowercase word.
     * @return true if it should be filtered out.
     */
    public static boolean isStopWord(String word) {
        return STOP_WORDS.contains(word);
    }
}
