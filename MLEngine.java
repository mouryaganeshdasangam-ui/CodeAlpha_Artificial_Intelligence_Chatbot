import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ============================================================
 * MLEngine.java — Machine Learning Intent Classifier
 * ============================================================
 * Implements TF-IDF vectorisation + Cosine Similarity for
 * intent classification without any external libraries.
 *
 * ML Techniques:
 *  1. Tokenisation       — normalise and split input into terms
 *  2. TF-IDF             — weight terms by frequency + rarity
 *  3. Cosine Similarity  — measure intent match confidence
 *  4. Centroid Vectors   — average TF-IDF per intent class
 *  5. Adaptive Learning  — persist new user patterns to disk
 *  6. Bigram Features    — two-word phrases improve accuracy
 * ============================================================
 */
public class MLEngine {

    // ── Result wrapper ───────────────────────────────────────
    public static class MLResult {
        public final String  intent;
        public final double  confidence;
        public final boolean highConfidence;

        public MLResult(String intent, double confidence) {
            this.intent         = intent;
            this.confidence     = confidence;
            this.highConfidence = confidence >= 0.40;
        }
        @Override public String toString() {
            return String.format("MLResult{intent='%s', confidence=%.2f}", intent, confidence);
        }
    }

    // ── Training corpus (intent → example phrases) ───────────
    private static final Map<String, String[]> TRAINING_DATA = new LinkedHashMap<>();
    static {
        TRAINING_DATA.put("greeting", new String[]{
            "hello","hi","hey","hi there","hello there","good morning",
            "good afternoon","good evening","howdy","greetings","what's up","sup","hiya","yo"
        });
        TRAINING_DATA.put("farewell", new String[]{
            "bye","goodbye","see you","see you later","take care","farewell",
            "later","cya","talk later","have a good day","have a nice day","exit","quit"
        });
        TRAINING_DATA.put("how_are_you", new String[]{
            "how are you","how are you doing","how do you do","how's it going",
            "how are things","are you okay","you doing well","how you doing"
        });
        TRAINING_DATA.put("name", new String[]{
            "what is your name","who are you","what are you called","tell me your name",
            "introduce yourself","what's your name","tell me about yourself","who is this"
        });
        TRAINING_DATA.put("time", new String[]{
            "what time is it","tell me the time","current time","what's the time",
            "time please","what is the time right now","what time is it now"
        });
        TRAINING_DATA.put("date", new String[]{
            "what is today's date","what date is it","today's date","current date",
            "what day is it today","tell me the date","what day of the week is it"
        });
        TRAINING_DATA.put("weather", new String[]{
            "how is the weather","what is the weather","weather today","is it raining",
            "what's the temperature","weather forecast","will it rain","is it sunny",
            "how hot is it","weather report","climate today"
        });
        TRAINING_DATA.put("java", new String[]{
            "tell me about java","what is java","java programming","java language",
            "explain java","java features","object oriented programming","oop concepts",
            "what is inheritance","explain polymorphism","what is encapsulation",
            "java tips","learn java","java basics","jvm jdk jre"
        });
        TRAINING_DATA.put("internship", new String[]{
            "internship info","code alpha internship","how to apply internship",
            "internship details","internship program","apply for internship",
            "internship duration","training program","get certificate",
            "code alpha program","internship opportunities","intern apply"
        });
        TRAINING_DATA.put("ai", new String[]{
            "what is artificial intelligence","explain ai","what is machine learning",
            "what is nlp","deep learning","neural network","what is a chatbot",
            "how does ai work","ai applications","machine learning algorithms"
        });
        TRAINING_DATA.put("joke", new String[]{
            "tell me a joke","make me laugh","say something funny","joke please",
            "can you joke","humor me","funny joke","programming joke","laugh"
        });
        TRAINING_DATA.put("motivation", new String[]{
            "inspire me","motivate me","give me a quote","motivational quote",
            "need inspiration","encourage me","wise words","say something inspiring","life quote"
        });
        TRAINING_DATA.put("thanks", new String[]{
            "thank you","thanks","thank you so much","appreciate it",
            "many thanks","cheers","great help","you are helpful","well done"
        });
        TRAINING_DATA.put("help", new String[]{
            "help","what can you do","show me commands","available commands",
            "what are your features","capabilities","list commands","options",
            "how do i use you","guide me","menu"
        });
        TRAINING_DATA.put("happy", new String[]{
            "i am happy","i'm happy","feeling good","great day","i feel great",
            "wonderful day","joyful","love it","amazing day","so good"
        });
        TRAINING_DATA.put("sad", new String[]{
            "i am sad","i'm sad","feeling down","depressed","unhappy",
            "miserable","crying","i feel bad","terrible day","not feeling well"
        });
        TRAINING_DATA.put("angry", new String[]{
            "i am angry","i'm angry","frustrated","annoyed","furious",
            "hate this","so mad","this sucks","irritated","very upset"
        });

        // ── 20 NEW INTENTS ──────────────────────────────────────
        TRAINING_DATA.put("technology", new String[]{
            "what is the internet","how does wifi work","what is a computer",
            "explain cloud computing","what is blockchain","what is 5g",
            "how does gps work","what is iot","internet of things",
            "what is virtual reality","explain augmented reality","what is quantum computing",
            "how does a cpu work","what is ram","difference between ssd and hdd"
        });
        TRAINING_DATA.put("programming", new String[]{
            "what is programming","how to code","learn coding","what is python",
            "what is javascript","explain algorithms","what is a data structure",
            "what is an api","how does the web work","what is html css",
            "what is a database","explain sql","what is version control git",
            "what is a loop","what is a function in programming","what is recursion"
        });
        TRAINING_DATA.put("career", new String[]{
            "how to get a job","career advice","resume tips","interview tips",
            "how to write a cover letter","career in technology","software engineer salary",
            "how to become a developer","job hunting tips","networking advice",
            "how to negotiate salary","career growth","how to get promoted",
            "freelancing tips","remote work","linkedin profile tips"
        });
        TRAINING_DATA.put("study", new String[]{
            "how to study","study tips","how to concentrate","improve memory",
            "how to pass exams","study techniques","how to focus","pomodoro technique",
            "how to learn faster","best way to study","study schedule",
            "how to take notes","improve grades","exam preparation"
        });
        TRAINING_DATA.put("science", new String[]{
            "what is gravity","explain evolution","what is dna","how do vaccines work",
            "what is photosynthesis","how does the brain work","explain atoms",
            "what is the speed of light","how do black holes form","what is relativity",
            "explain climate change","what is energy","how do planes fly",
            "why is the sky blue","what causes earthquakes","how does digestion work"
        });
        TRAINING_DATA.put("geography", new String[]{
            "what is the capital of india","largest country in the world",
            "what continent is australia","how many countries in the world",
            "what is the longest river","highest mountain in the world",
            "what is the deepest ocean","capital of usa","capital of japan",
            "what is population of china","where is amazon rainforest",
            "what are the seven wonders","capital of france","what is sahara desert"
        });
        TRAINING_DATA.put("history", new String[]{
            "when did world war 2 end","who invented the telephone","first man on moon",
            "who was napoleon","what is the french revolution","when was india independent",
            "who invented electricity","what is the cold war","history of internet",
            "who invented computer","history of artificial intelligence",
            "what is the industrial revolution","when was google founded","history of java language"
        });
        TRAINING_DATA.put("math", new String[]{
            "what is pi","what is a prime number","explain pythagoras theorem",
            "what is calculus","how to calculate percentage","what is fibonacci sequence",
            "explain probability","what is algebra","what is geometry",
            "how to find area of circle","what is a matrix","explain logarithms",
            "what is square root","what is infinity in math","basic arithmetic"
        });
        TRAINING_DATA.put("health", new String[]{
            "how to stay healthy","how much water to drink","how to lose weight",
            "benefits of exercise","how many hours to sleep","how to reduce stress",
            "what is meditation","benefits of yoga","how to improve immunity",
            "healthy diet tips","how to quit smoking","mental health tips",
            "how to reduce anxiety","importance of breakfast","benefits of walking"
        });
        TRAINING_DATA.put("food", new String[]{
            "what is a good breakfast","healthy food ideas","what is protein",
            "best foods for energy","how to cook rice","what is a balanced diet",
            "vegan food options","benefits of fruits","what is junk food",
            "how many calories per day","what is vitamin c","healthy snack ideas",
            "what is fiber in food","benefits of green tea","how to make coffee"
        });
        TRAINING_DATA.put("sports", new String[]{
            "what is cricket","who is the best footballer","explain the rules of football",
            "what is the olympics","how many players in basketball","who is virat kohli",
            "what is chess","explain tennis rules","history of cricket",
            "what is a marathon","who won the world cup","explain badminton",
            "what is swimming","who is ms dhoni","sports benefits for health"
        });
        TRAINING_DATA.put("music", new String[]{
            "what is music","types of music","who is ar rahman","explain classical music",
            "what is jazz","how to learn guitar","what is pop music",
            "best music for studying","what is a beat","what is rap music",
            "who invented piano","benefits of music","what is music theory",
            "difference between violin and cello","how to sing better"
        });
        TRAINING_DATA.put("movies", new String[]{
            "recommend a movie","best movies of all time","what is a good film",
            "recommend a sci fi movie","who is the best director","what won oscar",
            "explain inception movie","best bollywood movies","what is animation",
            "recommend comedy movie","how movies are made","what is cgi",
            "best horror movies","what is a documentary","movie recommendations"
        });
        TRAINING_DATA.put("riddle", new String[]{
            "give me a riddle","brain teaser","puzzle please","something tricky",
            "challenge my brain","give me a quiz","test my knowledge",
            "ask me something hard","trivia question","fun question"
        });
        TRAINING_DATA.put("philosophy", new String[]{
            "what is the meaning of life","what is happiness","why do we exist",
            "what is consciousness","are we alone in the universe","free will or destiny",
            "what is morality","what is success","what is love",
            "is life worth living","what is truth","philosophy of mind",
            "stoicism explanation","what is buddhism philosophy"
        });
        TRAINING_DATA.put("definition", new String[]{
            "define","what does mean","explain the word","meaning of",
            "what is the definition","what does it mean","describe","synonym for",
            "what is the difference between","compare","contrast"
        });
        TRAINING_DATA.put("bored", new String[]{
            "i am bored","i'm bored","nothing to do","entertain me",
            "give me something to do","i have free time","what should i do",
            "suggest an activity","i feel lazy","i need something fun"
        });
        TRAINING_DATA.put("compliment", new String[]{
            "you are great","you are amazing","you are smart","good bot",
            "you are helpful","best chatbot","i like you","you are awesome",
            "well done","you are intelligent","nice job","impressive"
        });
        TRAINING_DATA.put("apology", new String[]{
            "i am sorry","sorry","i apologise","my bad","forgive me",
            "i didn't mean that","excuse me","pardon me","i made a mistake"
        });
        TRAINING_DATA.put("capability", new String[]{
            "what can you do","what do you know","what are your skills",
            "how smart are you","what topics do you know","your abilities",
            "what subjects do you cover","what have you learned","your features",
            "show me what you can do","list your topics","what can i ask you"
        });
    }

    // ── File for persisting learned patterns ─────────────────
    private static final String LEARNED_FILE = "ml_learned.properties";

    // ── Internal state ───────────────────────────────────────
    /** Centroid TF-IDF vector per intent. */
    private final Map<String, Map<String, Double>> intentVectors = new HashMap<>();
    /** IDF score per term across all intents. */
    private final Map<String, Double> idf = new HashMap<>();
    /** Extra patterns learned at runtime. */
    private final Map<String, List<String>> learnedPatterns = new HashMap<>();
    /** Total predictions made (for analytics). */
    private int totalPredictions = 0;
    /** Complementary Naive Bayes classifier for ensemble classification. */
    private final NaiveBayesClassifier naiveBayes = new NaiveBayesClassifier();

    // Ensemble weights: must sum to 1.0
    private static final double TFIDF_WEIGHT = 0.55;
    private static final double NB_WEIGHT    = 0.45;

    // ── Constructor ──────────────────────────────────────────
    public MLEngine() {
        loadLearnedPatterns();
        buildModel();
        naiveBayes.train(TRAINING_DATA);  // train NB on same corpus
        System.out.println("[MLEngine] Initialised — " + TRAINING_DATA.size()
            + " intents, " + idf.size() + " TF-IDF terms, "
            + naiveBayes.getVocabularySize() + " NB vocab terms.");
    }

    // ── Public API ───────────────────────────────────────────

    /**
     * Classifies intent using a WEIGHTED ENSEMBLE of:
     *   1. TF-IDF centroid + Cosine Similarity (weight: 0.55)
     *   2. Multinomial Naive Bayes              (weight: 0.45)
     *
     * Each model classifies independently; their confidence scores
     * are blended. The intent with the highest blended score wins.
     * Records prediction to AnalyticsEngine for data science tracking.
     *
     * @param input Raw user text.
     * @return MLResult with winning intent and blended confidence score.
     */
    public MLResult classify(String input) {
        totalPredictions++;
        List<String> tokens = tokenize(input);
        if (tokens.isEmpty()) return new MLResult("unknown", 0.0);

        // ── Model 1: TF-IDF Cosine Similarity ──
        Map<String, Double> inputVec = computeTFIDF(tokens);
        String tfidfIntent = "unknown";
        double tfidfScore  = 0.0;
        for (Map.Entry<String, Map<String, Double>> entry : intentVectors.entrySet()) {
            double score = cosineSimilarity(inputVec, entry.getValue());
            if (score > tfidfScore) { tfidfScore = score; tfidfIntent = entry.getKey(); }
        }

        // ── Model 2: Naive Bayes ──
        MLResult nbResult  = naiveBayes.classify(input);
        String nbIntent    = nbResult.intent;
        double nbScore     = nbResult.confidence;

        // ── Ensemble: weighted vote across all intents ──
        Map<String, Double> blended = new HashMap<>();
        for (String intent : TRAINING_DATA.keySet()) {
            double tfidfContrib = (intent.equals(tfidfIntent) ? tfidfScore : 0.0) * TFIDF_WEIGHT;
            double nbContrib    = (intent.equals(nbIntent)    ? nbScore    : 0.0) * NB_WEIGHT;
            blended.put(intent, tfidfContrib + nbContrib);
        }
        String finalIntent = blended.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey).orElse("unknown");
        double finalConf = blended.getOrDefault(finalIntent, 0.0);

        // Record to AnalyticsEngine for data science reporting
        AnalyticsEngine.get().record(input,
            tfidfIntent, tfidfScore,
            nbIntent,    nbScore,
            finalIntent, finalConf,
            finalConf >= 0.40);

        return new MLResult(finalIntent, finalConf);
    }

    /**
     * Teach the engine a new user phrase for a given intent.
     * Persists to disk and rebuilds the model.
     */
    public void learn(String phrase, String intent) {
        learnedPatterns.computeIfAbsent(intent, k -> new ArrayList<>())
                       .add(phrase.toLowerCase().trim());
        saveLearnedPatterns();
        buildModel();
        System.out.println("[MLEngine] Learned: '" + phrase + "' → " + intent);
    }

    /** @return Total number of predictions made this session. */
    public int getTotalPredictions() { return totalPredictions; }

    /** @return List of all supported intent names. */
    public List<String> getIntents() {
        return new ArrayList<>(TRAINING_DATA.keySet());
    }

    // ── Model Building ───────────────────────────────────────

    /** Combines static training data + learned patterns, then builds TF-IDF vectors. */
    private void buildModel() {
        // Merge static + learned into one corpus
        Map<String, List<String>> corpus = new LinkedHashMap<>();
        for (Map.Entry<String, String[]> e : TRAINING_DATA.entrySet()) {
            corpus.put(e.getKey(), new ArrayList<>(Arrays.asList(e.getValue())));
        }
        for (Map.Entry<String, List<String>> e : learnedPatterns.entrySet()) {
            corpus.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).addAll(e.getValue());
        }

        int N = corpus.size();

        // Step 1 — Compute document frequency (how many intents contain each term)
        Map<String, Integer> df = new HashMap<>();
        for (List<String> phrases : corpus.values()) {
            Set<String> seen = new HashSet<>();
            for (String phrase : phrases) {
                for (String token : tokenize(phrase)) {
                    if (seen.add(token)) df.merge(token, 1, Integer::sum);
                }
            }
        }

        // Step 2 — Compute IDF = log(N / (1 + df))
        idf.clear();
        df.forEach((term, freq) -> idf.put(term, Math.log((double) N / (1.0 + freq))));

        // Step 3 — Build centroid TF-IDF vector per intent
        intentVectors.clear();
        for (Map.Entry<String, List<String>> entry : corpus.entrySet()) {
            String intent   = entry.getKey();
            List<String> phrases = entry.getValue();

            Map<String, Double> centroid = new HashMap<>();
            for (String phrase : phrases) {
                List<String> tokens = tokenize(phrase);
                Map<String, Double> vec = computeTFIDF(tokens);
                vec.forEach((term, score) -> centroid.merge(term, score, Double::sum));
            }
            // Average the centroid
            int count = phrases.size();
            centroid.replaceAll((term, val) -> val / count);
            intentVectors.put(intent, centroid);
        }
    }

    // ── TF-IDF Maths ─────────────────────────────────────────

    private Map<String, Double> computeTFIDF(List<String> tokens) {
        // TF — term frequency in this document
        Map<String, Double> tf = new HashMap<>();
        for (String t : tokens) tf.merge(t, 1.0, Double::sum);
        double total = tokens.size();
        tf.replaceAll((k, v) -> v / total);

        // TF-IDF = TF * IDF
        Map<String, Double> tfidf = new HashMap<>();
        tf.forEach((term, tfVal) -> {
            double idfVal = idf.getOrDefault(term, 0.0);
            tfidf.put(term, tfVal * idfVal);
        });
        return tfidf;
    }

    private double cosineSimilarity(Map<String, Double> a, Map<String, Double> b) {
        double dot = 0, magA = 0, magB = 0;
        for (Map.Entry<String, Double> e : a.entrySet()) {
            dot  += e.getValue() * b.getOrDefault(e.getKey(), 0.0);
            magA += e.getValue() * e.getValue();
        }
        for (double v : b.values()) magB += v * v;
        if (magA == 0 || magB == 0) return 0.0;
        return dot / (Math.sqrt(magA) * Math.sqrt(magB));
    }

    // ── Tokeniser ────────────────────────────────────────────

    /**
     * Tokenises text using the full NLP preprocessing pipeline:
     *   TextPreprocessor: contraction expansion → stop-word removal → stemming → synonym normalisation
     *   Then adds bigrams for richer phrase-level features.
     */
    private List<String> tokenize(String text) {
        // Stage 1: NLP preprocessing (stop words, stemming, synonyms)
        List<String> words = TextPreprocessor.preprocess(text);
        List<String> tokens = new ArrayList<>(words);
        // Stage 2: Bigrams for phrase-level features
        for (int i = 0; i < words.size() - 1; i++) {
            tokens.add(words.get(i) + "_" + words.get(i + 1));
        }
        return tokens;
    }

    // ── Persistence ──────────────────────────────────────────

    private void loadLearnedPatterns() {
        File f = new File(LEARNED_FILE);
        if (!f.exists()) return;
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq < 0) continue;
                String intent = line.substring(0, eq).trim();
                String phrase = line.substring(eq + 1).trim();
                learnedPatterns.computeIfAbsent(intent, k -> new ArrayList<>()).add(phrase);
            }
            System.out.println("[MLEngine] Loaded learned patterns from " + LEARNED_FILE);
        } catch (IOException e) {
            System.err.println("[MLEngine] Could not load learned patterns: " + e.getMessage());
        }
    }

    private void saveLearnedPatterns() {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(LEARNED_FILE))) {
            w.write("# Chinni AI — Learned patterns (auto-generated)");
            w.newLine();
            for (Map.Entry<String, List<String>> e : learnedPatterns.entrySet()) {
                for (String phrase : e.getValue()) {
                    w.write(e.getKey() + "=" + phrase);
                    w.newLine();
                }
            }
        } catch (IOException e) {
            System.err.println("[MLEngine] Could not save learned patterns: " + e.getMessage());
        }
    }
}
