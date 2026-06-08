import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * ============================================================
 * ResponseManager.java
 * ============================================================
 * Manages all response logic for the chatbot using hybrid
 * Natural Language Processing (ML + Rules) techniques.
 *
 * OOP Concepts Demonstrated:
 *  - Encapsulation: All response data is private; accessed via public methods.
 *  - Abstraction: Complex matching logic is hidden behind clean method calls.
 *  - Polymorphism: getResponse() can be extended/overridden in subclasses.
 *
 * NLP Techniques Used:
 *  - Keyword Extraction: Input is scanned for known keywords.
 *  - Lowercasing: All input is normalised to lowercase before matching.
 *  - Frequency Tracking: Keywords are counted to simulate ML-like learning.
 *  - Sentiment Detection: Positive/negative/angry sentiment words are identified.
 * ============================================================
 */
public class ResponseManager {

    // ----------------------------------------------------------------
    // Fields
    // ----------------------------------------------------------------

    /** Tracks how many times each keyword has been mentioned (simulates learning). */
    private final Map<String, Integer> keywordFrequency;
    /** Random instance for selecting varied responses to the same intent. */
    private final Random random;
    /** ML engine for TF-IDF intent classification. */
    private final MLEngine ml;

    // ----------------------------------------------------------------
    // Predefined Response Banks
    // ----------------------------------------------------------------

    /** Multiple greeting responses to keep the conversation fresh. */
    private static final String[] GREETING_RESPONSES = {
        "Hello! 👋 Great to see you! How can I assist you today?",
        "Hi there! 😊 I'm Chinni, your AI assistant. What can I do for you?",
        "Hey! Welcome back! Ready to help you with anything you need.",
        "Good to meet you! I'm here to help. Ask me anything!"
    };

    /** Farewell responses. */
    private static final String[] FAREWELL_RESPONSES = {
        "Goodbye! 👋 It was a pleasure chatting with you!",
        "See you later! Have a wonderful day! 😊",
        "Bye! Take care and come back anytime you need help!",
        "Farewell! It was great talking to you. Until next time!"
    };

    /** Responses for 'how are you' type queries. */
    private static final String[] HOW_ARE_YOU_RESPONSES = {
        "I'm doing fantastic, thanks for asking! 🤖✨ How about you?",
        "As an AI, I'm always at 100%! Ready to help you today.",
        "I'm great! Energised and ready to assist. What's on your mind?",
        "Never been better! I love helping people. What do you need?"
    };

    /** Sentiment-specific responses. */
    private static final String[] HAPPY_RESPONSES = {
        "That's wonderful to hear! 😄 Your positivity is contagious!",
        "Love the energy! 🎉 Let's keep this great vibe going!",
        "Awesome! Happiness is the best fuel. How can I help you today?"
    };

    private static final String[] SAD_RESPONSES = {
        "I'm sorry to hear that. 😔 Remember, tough times never last.",
        "I understand. It's okay to feel that way sometimes. I'm here for you. 💙",
        "Sending you virtual support! Things will get better. How can I help cheer you up?"
    };

    private static final String[] ANGRY_RESPONSES = {
        "I'm sorry if something upset you. 😟 Let me try to help make it better.",
        "I understand your frustration. Let's work through this together calmly.",
        "I hear you. Take a deep breath — I'm here to help resolve things. 🤝"
    };

    private static final String[] EXCITED_RESPONSES = {
        "Whoa, I love that energy!! 🚀 What are you excited about?",
        "The excitement is infectious! 🎊 Tell me more!",
        "That's the spirit! 🌟 Let's channel that excitement productively!"
    };

    /** Internship information responses. */
    private static final String[] INTERNSHIP_RESPONSES = {
        "🎓 Code Alpha offers internships in:\n"
            + "   • Artificial Intelligence & Machine Learning\n"
            + "   • Web Development (Front-end & Full-stack)\n"
            + "   • Mobile App Development\n"
            + "   • Data Science & Analytics\n"
            + "   • Cybersecurity\n"
            + "   Duration: Typically 4-8 weeks | Mode: Remote\n"
            + "   📧 Apply at: www.codealpha.tech",
        "💼 Internship at Code Alpha includes hands-on projects, mentorship,\n"
            + "   and a certificate upon completion. A great platform to build\n"
            + "   your portfolio and real-world skills!",
    };

    /** Java programming responses. */
    private static final String[] JAVA_RESPONSES = {
        "☕ Java is a powerful, object-oriented programming language!\n"
            + "   Key features:\n"
            + "   • Platform Independence (Write Once, Run Anywhere)\n"
            + "   • Strong OOP support (Classes, Inheritance, Polymorphism)\n"
            + "   • Robust standard library (java.util, java.io, java.net)\n"
            + "   • Multi-threading and concurrency support\n"
            + "   • Used in Android development, enterprise apps, and big data.",
        "☕ Java Tips:\n"
            + "   • Always use meaningful variable names\n"
            + "   • Follow the SOLID principles\n"
            + "   • Use try-with-resources for file handling\n"
            + "   • Prefer ArrayList over arrays for dynamic collections\n"
            + "   • Use interfaces for abstraction and loose coupling",
    };

    /** Weather simulation responses. */
    private static final String[] WEATHER_RESPONSES = {
        "🌤️ Simulated Weather Report:\n"
            + "   Today: Partly Cloudy, 28°C / 82°F\n"
            + "   Humidity: 65% | Wind: 12 km/h NE\n"
            + "   Evening: Clear skies expected. Perfect for a walk!",
        "☀️ Simulated Weather Report:\n"
            + "   Today: Sunny with a gentle breeze, 31°C / 87°F\n"
            + "   UV Index: High — don't forget sunscreen!\n"
            + "   Evening: Slight chance of showers around 8 PM.",
        "🌧️ Simulated Weather Report:\n"
            + "   Today: Overcast with light rain, 22°C / 72°F\n"
            + "   Humidity: 80% | Wind: 20 km/h SW\n"
            + "   Tip: Carry an umbrella today! ☂️",
    };

    /** Default fallback responses when no keyword is matched. */
    private static final String[] DEFAULT_RESPONSES = {
        "Hmm, I'm not sure about that. Try asking about: Java, AI, health, science, sports, movies, math, careers! 🤔",
        "Interesting! I don't have a specific answer, but I know about: technology, history, geography, music, food. Type 'help'!",
        "I didn't quite catch that. I can help with: coding, study tips, career advice, jokes, riddles, motivation. Try one!",
        "I'm still learning! 📚 Ask me about science, health, sports, or any topic you're curious about.",
        "Good question! Try rephrasing or type 'capabilities' to see what I know."
    };

    // ── NEW RESPONSE BANKS ────────────────────────────────────

    private static final String[] TECHNOLOGY_RESPONSES = {
        "💻 Technology Explained:\n"
            + "   • Internet: Global network of interconnected computers using TCP/IP\n"
            + "   • WiFi: Wireless networking using radio waves (2.4 GHz / 5 GHz)\n"
            + "   • Cloud Computing: Storing and processing data on remote servers\n"
            + "   • 5G: 5th gen mobile network — up to 10 Gbps, <1ms latency\n"
            + "   • Blockchain: Distributed, immutable ledger of transactions",
        "🔧 Modern Tech Concepts:\n"
            + "   • IoT: Everyday objects connected to the internet (smart home)\n"
            + "   • VR/AR: Immersive digital experiences overlaid on reality\n"
            + "   • Quantum Computing: Uses qubits instead of bits for exponential speed\n"
            + "   • CPU: Central Processing Unit — the brain of the computer\n"
            + "   • SSD vs HDD: SSDs use flash memory, HDDs use spinning disks — SSDs are 5–10x faster",
    };

    private static final String[] PROGRAMMING_RESPONSES = {
        "👨‍💻 Programming Languages:\n"
            + "   • Python: Simple syntax, great for AI/ML, data science\n"
            + "   • JavaScript: Runs in browsers, powers web interactivity\n"
            + "   • Java: OOP, platform-independent, enterprise and Android\n"
            + "   • C++: Fast, used in game engines and system software\n"
            + "   • SQL: Query language for relational databases",
        "🧩 Core Programming Concepts:\n"
            + "   • Algorithm: Step-by-step procedure to solve a problem\n"
            + "   • Data Structure: Way to organise data (Array, List, Tree, Map)\n"
            + "   • API: Interface for two applications to communicate\n"
            + "   • Recursion: A function that calls itself until a base case\n"
            + "   • Git: Version control system to track code changes",
    };

    private static final String[] CAREER_RESPONSES = {
        "💼 Career Tips for Tech:\n"
            + "   1. Build real projects — GitHub portfolio is your CV\n"
            + "   2. Learn in public — write blogs, contribute to open source\n"
            + "   3. Master one language deeply before spreading wide\n"
            + "   4. Practice coding daily (LeetCode, HackerRank)\n"
            + "   5. Network actively — LinkedIn, tech meetups, hackathons",
        "📝 Interview Preparation:\n"
            + "   • Technical: DSA, System Design, OOP principles\n"
            + "   • Behavioural: Use the STAR method (Situation, Task, Action, Result)\n"
            + "   • Research the company thoroughly before the interview\n"
            + "   • Ask thoughtful questions at the end\n"
            + "   • Negotiate salary — know your market value!",
    };

    private static final String[] STUDY_RESPONSES = {
        "📚 Proven Study Techniques:\n"
            + "   • Pomodoro: Study 25 min, break 5 min — repeat 4x, then long break\n"
            + "   • Active Recall: Test yourself instead of just re-reading\n"
            + "   • Spaced Repetition: Review material at increasing intervals\n"
            + "   • Feynman Technique: Explain concepts simply to understand deeply\n"
            + "   • Mind Maps: Visual organisation of complex topics",
        "🧠 Focus & Memory Tips:\n"
            + "   • Study in 90-minute blocks (one ultradian cycle)\n"
            + "   • Eliminate phone notifications during study sessions\n"
            + "   • Sleep 7–8 hours — memory consolidation happens during sleep\n"
            + "   • Exercise regularly — boosts BDNF (brain growth protein)\n"
            + "   • Teach what you learn — the best way to retain information",
    };

    private static final String[] SCIENCE_RESPONSES = {
        "🔬 Science Facts:\n"
            + "   • Gravity: Force of attraction between masses (F = Gm₁m₂/r²)\n"
            + "   • Speed of Light: 299,792,458 m/s (c) in a vacuum\n"
            + "   • DNA: Double helix of 4 bases (A, T, G, C) encoding life\n"
            + "   • Photosynthesis: 6CO₂ + 6H₂O + light → C₆H₁₂O₆ + 6O₂\n"
            + "   • Black Holes: Regions where gravity overcomes light's escape velocity",
        "🧪 More Science:\n"
            + "   • Sky is blue: Rayleigh scattering — blue light scatters most\n"
            + "   • Vaccines: Train immune system with weakened/inactivated pathogens\n"
            + "   • Climate Change: CO₂ traps infrared radiation (greenhouse effect)\n"
            + "   • Planes fly: Bernoulli principle — faster air above wing = lower pressure\n"
            + "   • Earthquakes: Tectonic plates slipping at fault lines",
    };

    private static final String[] GEOGRAPHY_RESPONSES = {
        "🌍 World Geography:\n"
            + "   • Largest Country: Russia (17.1 million km²)\n"
            + "   • Longest River: Nile (6,650 km) or Amazon (by volume)\n"
            + "   • Highest Mountain: Mount Everest (8,849 m)\n"
            + "   • Deepest Ocean: Pacific (Mariana Trench, ~11 km)\n"
            + "   • Most populated: China (~1.4 billion), India (~1.4 billion)",
        "🗺️ Capitals:\n"
            + "   • India: New Delhi   | USA: Washington D.C.\n"
            + "   • Japan: Tokyo       | France: Paris\n"
            + "   • UK: London         | China: Beijing\n"
            + "   • Australia: Canberra| Brazil: Brasília\n"
            + "   • 195 countries in the world (193 UN members)",
    };

    private static final String[] HISTORY_RESPONSES = {
        "📜 Key Historical Events:\n"
            + "   • WW2 ended: September 2, 1945 (Japan's surrender)\n"
            + "   • India's Independence: August 15, 1947\n"
            + "   • Moon Landing: July 20, 1969 (Apollo 11, Neil Armstrong)\n"
            + "   • Internet invented: 1969 (ARPANET), World Wide Web: 1991\n"
            + "   • Google founded: September 4, 1998 by Larry Page & Sergey Brin",
        "💡 Inventions:\n"
            + "   • Telephone: Alexander Graham Bell (1876)\n"
            + "   • Electricity (practical): Thomas Edison & Nikola Tesla\n"
            + "   • Computer: Charles Babbage (concept), ENIAC (1945, first electronic)\n"
            + "   • Java language: James Gosling at Sun Microsystems (1995)\n"
            + "   • AI term coined: John McCarthy at Dartmouth Conference (1956)",
    };

    private static final String[] MATH_RESPONSES = {
        "📐 Mathematics:\n"
            + "   • π (Pi) ≈ 3.14159265... (circumference / diameter)\n"
            + "   • Pythagoras: a² + b² = c² (right triangle)\n"
            + "   • Fibonacci: 0,1,1,2,3,5,8,13,21... (each = sum of previous two)\n"
            + "   • Prime Number: divisible only by 1 and itself (2,3,5,7,11,13...)\n"
            + "   • Area of Circle: A = πr²",
        "🔢 More Math Concepts:\n"
            + "   • Percentage: (part/whole) × 100\n"
            + "   • Algebra: solving equations with unknown variables\n"
            + "   • Calculus: study of change (differentiation & integration)\n"
            + "   • Logarithm: log_b(x) = y means b^y = x\n"
            + "   • Matrix: rectangular array of numbers used in linear algebra",
    };

    private static final String[] HEALTH_RESPONSES = {
        "💪 Health & Wellness:\n"
            + "   • Hydration: Drink 8–10 glasses (2–2.5L) of water daily\n"
            + "   • Sleep: Adults need 7–9 hours for optimal brain function\n"
            + "   • Exercise: 150 min/week moderate or 75 min vigorous activity\n"
            + "   • Mental health: Practice mindfulness, journaling, and gratitude\n"
            + "   • Stress reduction: Deep breathing (4-7-8 technique) works well",
        "🥗 Healthy Living Tips:\n"
            + "   • Eat more: vegetables, fruits, legumes, whole grains\n"
            + "   • Limit: processed food, sugar, saturated fats\n"
            + "   • Meditation: Even 10 min/day reduces cortisol significantly\n"
            + "   • Walk: 10,000 steps/day associated with better cardiovascular health\n"
            + "   • Immunity: Sleep, vitamin D, zinc, and exercise are key boosters",
    };

    private static final String[] FOOD_RESPONSES = {
        "🍎 Nutrition Basics:\n"
            + "   • Protein: Muscle building — eggs, chicken, lentils, tofu\n"
            + "   • Carbs: Main energy source — rice, oats, whole wheat bread\n"
            + "   • Fats: Brain health — avocado, nuts, olive oil, fish\n"
            + "   • Vitamin C: Immunity boost — oranges, guava, bell peppers\n"
            + "   • Average adult needs ~2000–2500 calories/day",
        "☕ Food Tips:\n"
            + "   • Breakfast: Most important meal — fuel your brain for the day\n"
            + "   • Green Tea: Antioxidants + mild caffeine, zero calories\n"
            + "   • Fiber: Aids digestion — found in vegetables, fruits, beans\n"
            + "   • Junk food: High in sugar, salt, unhealthy fats — eat sparingly\n"
            + "   • Healthy snacks: Nuts, yogurt, hummus, fresh fruits",
    };

    private static final String[] SPORTS_RESPONSES = {
        "⚽ Sports World:\n"
            + "   • Cricket: 11 players per side; formats: Test, ODI, T20\n"
            + "   • Football (Soccer): 11 players; most popular sport globally\n"
            + "   • Basketball: 5 players; NBA is the top league worldwide\n"
            + "   • Virat Kohli: One of India's greatest cricketers, over 80 international centuries\n"
            + "   • MS Dhoni: Legendary wicketkeeper, World Cup winner 2007 & 2011",
        "🏆 Sports Facts:\n"
            + "   • Chess: 2 players, 64 squares, originated in India (Chaturanga)\n"
            + "   • Olympics: Held every 4 years, Summer & Winter editions\n"
            + "   • Marathon: 42.195 km (26.2 miles) — origin: Battle of Marathon, 490 BC\n"
            + "   • Badminton: Highest speed sport — shuttlecock can reach 420 km/h\n"
            + "   • Sports benefits: Improves heart health, mood, focus, teamwork",
    };

    private static final String[] MUSIC_RESPONSES = {
        "🎵 Music World:\n"
            + "   • AR Rahman: Oscar-winning Indian composer (Jai Ho, Roja)\n"
            + "   • Classical Music: Bach, Beethoven, Mozart — foundational Western music\n"
            + "   • Jazz: Improvised, originated in New Orleans (early 1900s)\n"
            + "   • Pop: Short for 'popular music' — catchy, mainstream, radio-friendly\n"
            + "   • Piano: Invented by Bartolomeo Cristofori around 1700",
        "🎶 Music Benefits:\n"
            + "   • Boosts mood by releasing dopamine\n"
            + "   • Classical/lo-fi music aids concentration while studying\n"
            + "   • Playing an instrument improves memory and fine motor skills\n"
            + "   • Music therapy used for anxiety, depression, and pain management\n"
            + "   • Learning guitar: Start with 3 chords — G, C, D (plays 100s of songs!)",
    };

    private static final String[] MOVIES_RESPONSES = {
        "🎬 Movie Recommendations:\n"
            + "   Sci-Fi: Interstellar, Inception, The Matrix, Arrival\n"
            + "   Drama: The Shawshank Redemption, Forrest Gump, 3 Idiots\n"
            + "   Comedy: The Grand Budapest Hotel, Superbad, Hera Pheri\n"
            + "   Horror: Get Out, A Quiet Place, Hereditary\n"
            + "   Bollywood: Lagaan, Dangal, Dilwale Dulhania Le Jayenge",
        "🏆 Oscar Best Picture Winners:\n"
            + "   • Oppenheimer (2024) | Everything Everywhere All at Once (2023)\n"
            + "   • CGI (Computer Generated Imagery): Digital visual effects in films\n"
            + "   • Christopher Nolan: Renowned for mind-bending narratives (Inception, Tenet)\n"
            + "   • Documentaries: Non-fiction films exploring real events and people\n"
            + "   • Animation: Spirited Away, Toy Story, The Lion King are classics",
    };

    private static final String[] RIDDLES = {
        "🧩 Riddle: I speak without a mouth and hear without ears.\n   I have no body but come alive with wind. What am I?\n   (Answer: An echo)",
        "🧩 Riddle: The more you take, the more you leave behind. What am I?\n   (Answer: Footsteps)",
        "🧩 Riddle: I have cities but no houses, mountains but no trees, water but no fish. What am I?\n   (Answer: A map)",
        "🧩 Riddle: What has hands but cannot clap?\n   (Answer: A clock)",
        "🧩 Riddle: What gets wetter the more it dries?\n   (Answer: A towel)",
        "🧩 Riddle: I am not alive but I grow. I don't have lungs but I need air. What am I?\n   (Answer: Fire)",
        "🧩 Riddle: What can travel around the world while staying in a corner?\n   (Answer: A postage stamp)",
        "🧩 Trivia: What programming language was Java originally called?\n   (Answer: Oak! James Gosling created it in 1991)",
        "🧩 Trivia: How many bytes are in a gigabyte?\n   (Answer: 1,073,741,824 bytes exactly, or ~1 billion)"
    };

    private static final String[] PHILOSOPHY_RESPONSES = {
        "🤔 Philosophy:\n"
            + "   Aristotle: 'Happiness is the meaning and purpose of life.'\n"
            + "   Stoicism: Focus only on what you can control — let go of the rest.\n"
            + "   Viktor Frankl: 'He who has a why can endure any how.'\n"
            + "   Alan Watts: 'You are the universe experiencing itself.'\n"
            + "   The meaning of life is — perhaps — to find your own meaning.",
        "💭 Deep Thoughts:\n"
            + "   • Consciousness: Scientists still can't fully explain subjective experience.\n"
            + "   • Free Will vs Determinism: Are your choices truly free, or shaped by prior causes?\n"
            + "   • Success ≠ happiness; happiness ≠ success — but both can coexist.\n"
            + "   • Buddhism: Suffering comes from attachment; peace comes from acceptance.\n"
            + "   • 'Know thyself' — Socrates. Self-awareness is the root of wisdom.",
    };

    private static final String[] BORED_RESPONSES = {
        "😄 Beat boredom with these ideas:\n"
            + "   🎯 Try: Learn a new programming concept today!\n"
            + "   📚 Try: Read 10 pages of a book\n"
            + "   🏃 Try: Go for a 20-minute walk\n"
            + "   🎵 Try: Learn the first 3 chords on a guitar\n"
            + "   💡 Try: Watch a TED Talk — expand your mind!",
        "🎲 Fun Activities:\n"
            + "   • Ask me a riddle — type 'give me a riddle'\n"
            + "   • Ask me for a joke — type 'tell me a joke'\n"
            + "   • Ask me something random — science, history, music\n"
            + "   • Try the Pomodoro technique for a productive session\n"
            + "   • Explore a new programming language online!",
    };

    private static final String[] COMPLIMENT_RESPONSES = {
        "😊 Thank you so much! That genuinely means a lot to me!\n   I'm doing my best to be as helpful as possible. Keep the questions coming!",
        "🤖 Aww, you're too kind! I'm just doing what I was built for.\n   Your curiosity makes me better. Ask me anything!",
        "💙 Thank you! Compliments fuel my circuits! 😄\n   Is there something specific I can help you with today?",
    };

    private static final String[] APOLOGY_RESPONSES = {
        "No need to apologise! 😊 I'm here to help, no matter what.\n   What can I assist you with?",
        "All good! I never hold grudges — I'm an AI after all. 😄\n   Let's start fresh! What would you like to know?",
        "No worries at all! I appreciate your thoughtfulness. How can I help you today?",
    };

    private static final String[] CAPABILITY_RESPONSES = {
        "🤖 Here's what I, Chinni AI, can help you with:\n"
            + "   📚 Knowledge: Science, Math, History, Geography, Technology\n"
            + "   💻 Tech: Java, Programming, Algorithms, AI/ML, Databases\n"
            + "   🎯 Career: Resume tips, Interview prep, Career advice\n"
            + "   🌟 Life: Health tips, Study techniques, Motivation, Philosophy\n"
            + "   🎉 Fun: Jokes, Riddles, Movie recs, Music, Sports facts\n"
            + "   ⏰ Utilities: Current time, Date, Weather simulation\n"
            + "   🔊 Voice: I speak my responses (toggle with Voice button)\n"
            + "   🧠 ML: TF-IDF + Naive Bayes ensemble classifies your intent",
    };

    // ----------------------------------------------------------------
    // Constructor
    // ----------------------------------------------------------------

    /**
     * Constructs a new ResponseManager and initialises the frequency map.
     * The frequency map simulates a learning system by tracking which
     * topics the user asks about most.
     */
    public ResponseManager() {
        this.keywordFrequency = new HashMap<>();
        this.random           = new Random();
        this.ml               = new MLEngine();
    }

    // ----------------------------------------------------------------
    // Public API
    // ----------------------------------------------------------------

    /**
     * Main entry point for response generation.
     * Applies NLP pipeline: normalise → detect sentiment → match keywords → return response.
     *
     * @param userInput The raw input string from the user.
     * @return A formatted response string.
     */
    public String getResponse(String userInput) {
        String normalised = userInput.toLowerCase().trim();

        // NLP Step 1: Detect sentiment (highest priority — overrides ML)
        String sentiment = detectSentiment(normalised);
        if (sentiment != null) return getSentimentResponse(sentiment);

        // NLP Step 2: ML classification (TF-IDF + cosine similarity)
        MLEngine.MLResult result = ml.classify(normalised);
        if (result.highConfidence) {
            String mlResponse = mapIntentToResponse(result.intent, normalised);
            if (mlResponse != null) {
                trackKeyword(result.intent);
                return mlResponse;
            }
        }

        // NLP Step 3: Rule-based keyword fallback
        return matchKeywords(normalised);
    }

    /**
     * Returns the last MLEngine result for a given input.
     * Used by the web server to include ML metadata in JSON responses.
     */
    public MLEngine.MLResult classifyOnly(String input) {
        return ml.classify(input.toLowerCase().trim());
    }

    /**
     * Teach the ML engine a new labelled example.
     * @param phrase User phrase.
     * @param intent Target intent label.
     */
    public void learn(String phrase, String intent) {
        ml.learn(phrase, intent);
    }

    /**
     * Maps an ML-classified intent string to a response string.
     * Returns null if the intent is not handled (triggers keyword fallback).
     */
    private String mapIntentToResponse(String intent, String input) {
        return switch (intent) {
            // ── Original intents ──
            case "greeting"    -> pickRandom(GREETING_RESPONSES);
            case "farewell"    -> pickRandom(FAREWELL_RESPONSES);
            case "how_are_you" -> pickRandom(HOW_ARE_YOU_RESPONSES);
            case "name"        -> "🤖 I'm Chinni — your AI-powered chatbot built with Java!\n"
                                + "   I use TF-IDF + Naive Bayes ensemble ML to understand you!\n"
                                + "   Created as part of a Code Alpha AI internship project.";
            case "time"        -> { String t = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
                                   yield "🕐 The current time is: " + t; }
            case "date"        -> { String d = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy"));
                                   yield "📅 Today's date is: " + d; }
            case "weather"     -> pickRandom(WEATHER_RESPONSES);
            case "java"        -> pickRandom(JAVA_RESPONSES);
            case "internship"  -> pickRandom(INTERNSHIP_RESPONSES);
            case "ai"          -> "🧠 Artificial Intelligence:\n"
                                + "   • ML: Systems that learn from data (I use TF-IDF + Naive Bayes)\n"
                                + "   • NLP: Understanding human language (what I do!)\n"
                                + "   • Deep Learning: Neural networks with many layers\n"
                                + "   • Computer Vision: Teaching machines to see\n"
                                + "   • AI is NOT magic — it's maths, statistics, and data!";
            case "joke"        -> getJoke();
            case "motivation"  -> getMotivationalQuote();
            case "thanks"      -> "You're very welcome! 😊 That's what I'm here for!";
            case "help"        -> buildHelpMenu();
            case "happy"       -> pickRandom(HAPPY_RESPONSES);
            case "sad"         -> pickRandom(SAD_RESPONSES);
            case "angry"       -> pickRandom(ANGRY_RESPONSES);
            // ── New intents ──
            case "technology"  -> pickRandom(TECHNOLOGY_RESPONSES);
            case "programming" -> pickRandom(PROGRAMMING_RESPONSES);
            case "career"      -> pickRandom(CAREER_RESPONSES);
            case "study"       -> pickRandom(STUDY_RESPONSES);
            case "science"     -> pickRandom(SCIENCE_RESPONSES);
            case "geography"   -> pickRandom(GEOGRAPHY_RESPONSES);
            case "history"     -> pickRandom(HISTORY_RESPONSES);
            case "math"        -> pickRandom(MATH_RESPONSES);
            case "health"      -> pickRandom(HEALTH_RESPONSES);
            case "food"        -> pickRandom(FOOD_RESPONSES);
            case "sports"      -> pickRandom(SPORTS_RESPONSES);
            case "music"       -> pickRandom(MUSIC_RESPONSES);
            case "movies"      -> pickRandom(MOVIES_RESPONSES);
            case "riddle"      -> pickRandom(RIDDLES);
            case "philosophy"  -> pickRandom(PHILOSOPHY_RESPONSES);
            case "definition"  -> "📖 Could you specify the word or concept you'd like me to define?\n"
                                + "   Example: 'define algorithm' or 'what does API mean?'";
            case "bored"       -> pickRandom(BORED_RESPONSES);
            case "compliment"  -> pickRandom(COMPLIMENT_RESPONSES);
            case "apology"     -> pickRandom(APOLOGY_RESPONSES);
            case "capability"  -> pickRandom(CAPABILITY_RESPONSES);
            default            -> null;  // triggers keyword fallback
        };
    }

    /**
     * Detects the overall sentiment of the user's message.
     * Uses a simple keyword-based sentiment lexicon.
     *
     * @param input Normalised user input.
     * @return "happy", "sad", "angry", "excited", or null if no sentiment detected.
     */
    public String detectSentiment(String input) {
        // Positive / happy keywords
        String[] happyKeywords = {"i am happy", "i'm happy", "feeling good", "great day",
            "so good", "wonderful", "joyful", "love it", "amazing", "i feel great"};
        for (String kw : happyKeywords) {
            if (input.contains(kw)) {
                trackKeyword("happy");
                return "happy";
            }
        }

        // Sad keywords
        String[] sadKeywords = {"i am sad", "i'm sad", "feeling down", "depressed",
            "unhappy", "miserable", "crying", "i feel bad", "terrible day", "not good"};
        for (String kw : sadKeywords) {
            if (input.contains(kw)) {
                trackKeyword("sad");
                return "sad";
            }
        }

        // Angry keywords
        String[] angryKeywords = {"i am angry", "i'm angry", "frustrated", "annoyed",
            "furious", "hate this", "so mad", "this sucks", "ugh", "irritated"};
        for (String kw : angryKeywords) {
            if (input.contains(kw)) {
                trackKeyword("angry");
                return "angry";
            }
        }

        // Excited keywords
        String[] excitedKeywords = {"so excited", "i am excited", "i'm excited",
            "can't wait", "thrilled", "pumped", "hyped", "ecstatic", "super happy"};
        for (String kw : excitedKeywords) {
            if (input.contains(kw)) {
                trackKeyword("excited");
                return "excited";
            }
        }

        return null; // No sentiment detected
    }

    /**
     * Returns a response bank entry based on detected sentiment.
     *
     * @param sentiment One of: "happy", "sad", "angry", "excited".
     * @return A suitable empathetic response string.
     */
    private String getSentimentResponse(String sentiment) {
        return switch (sentiment) {
            case "happy"   -> pickRandom(HAPPY_RESPONSES);
            case "sad"     -> pickRandom(SAD_RESPONSES);
            case "angry"   -> pickRandom(ANGRY_RESPONSES);
            case "excited" -> pickRandom(EXCITED_RESPONSES);
            default        -> pickRandom(DEFAULT_RESPONSES);
        };
    }

    /**
     * Keyword-based NLP matcher. Scans the normalised input for topic
     * keywords and returns a relevant response.
     *
     * @param input Normalised (lowercase, trimmed) user input.
     * @return A matched or default response string.
     */
    private String matchKeywords(String input) {

        // --- Greetings ---
        // Use whole-word matching for short keywords like "hi" and "hey" to avoid
        // false matches inside longer words (e.g. "hi" inside "internship").
        if (containsWholeWord(input, "hello", "hi", "hey", "howdy", "greetings",
                "sup") ||
            containsAny(input, "good morning", "good afternoon", "good evening",
                "good night", "what's up")) {
            trackKeyword("greeting");
            return pickRandom(GREETING_RESPONSES);
        }

        // --- Farewells ---
        if (containsAny(input, "bye", "goodbye", "see you", "take care",
                "later", "farewell", "quit", "exit")) {
            trackKeyword("farewell");
            return pickRandom(FAREWELL_RESPONSES);
        }

        // --- How are you ---
        if (containsAny(input, "how are you", "how do you do", "how's it going",
                "how are things", "you okay", "are you fine")) {
            trackKeyword("how_are_you");
            return pickRandom(HOW_ARE_YOU_RESPONSES);
        }

        // --- Chatbot name ---
        if (containsAny(input, "your name", "who are you", "what are you",
                "what's your name", "introduce yourself", "tell me about yourself")) {
            trackKeyword("name");
            return "🤖 I'm Chinni — your AI-powered chatbot built with Java!\n"
                 + "   I was created as part of a Code Alpha internship project.\n"
                 + "   I use hybrid NLP (Machine Learning + Rules) to understand and respond to your queries.\n"
                 + "   Ask me about Java, time, weather, internships, and more!";
        }

        // --- Current time ---
        if (containsAny(input, "what time", "current time", "tell me the time",
                "what's the time", "time now", "time is it")) {
            trackKeyword("time");
            String timeNow = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
            return "🕐 The current time is: " + timeNow;
        }

        // --- Current date ---
        if (containsAny(input, "what date", "today's date", "what is the date",
                "current date", "what day", "today is")) {
            trackKeyword("date");
            String dateNow = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy"));
            return "📅 Today's date is: " + dateNow;
        }

        // --- Weather ---
        if (containsAny(input, "weather", "temperature", "rain", "sunny",
                "forecast", "climate", "hot", "cold", "humid")) {
            trackKeyword("weather");
            return pickRandom(WEATHER_RESPONSES);
        }

        // --- Java Programming ---
        if (containsAny(input, "java", "programming", "coding", "oop", "object oriented",
                "class", "inheritance", "polymorphism", "encapsulation", "abstraction",
                "arraylist", "exception", "interface", "jvm", "jdk")) {
            trackKeyword("java");
            return pickRandom(JAVA_RESPONSES);
        }

        // --- Internship ---
        if (containsAny(input, "internship", "code alpha", "intern", "training",
                "programme", "program", "apply", "certificate", "duration")) {
            trackKeyword("internship");
            return pickRandom(INTERNSHIP_RESPONSES);
        }

        // --- AI / Chatbot ---
        if (containsAny(input, "artificial intelligence", "ai", "machine learning",
                "chatbot", "nlp", "neural", "deep learning", "robot")) {
            trackKeyword("ai");
            return "🧠 Artificial Intelligence (AI) is the simulation of human intelligence in machines.\n"
                 + "   I use hybrid NLP (Machine Learning + Rules) to understand your inputs.\n"
                 + "   Key AI branches: Machine Learning, Deep Learning, NLP, Computer Vision.\n"
                 + "   Fun fact: Java is widely used in AI/ML pipelines and big data frameworks like Hadoop!";
        }

        // --- Help command ---
        if (containsAny(input, "help", "what can you do", "commands", "options",
                "capabilities", "menu")) {
            trackKeyword("help");
            return buildHelpMenu();
        }

        // --- Thank you ---
        if (containsAny(input, "thank", "thanks", "appreciate", "grateful", "cheers")) {
            trackKeyword("thanks");
            return "You're very welcome! 😊 That's what I'm here for. Anything else I can help with?";
        }

        // --- Age / Creation ---
        if (containsAny(input, "how old", "your age", "when were you created", "your version")) {
            trackKeyword("age");
            return "🤖 I was created in June 2026 as part of a Code Alpha internship project.\n"
                 + "   Version: Chinni v1.0 — powered by Java with hybrid NLP.\n"
                 + "   I'm always improving! 🚀";
        }

        // --- Jokes ---
        if (containsAny(input, "joke", "funny", "laugh", "humor", "make me laugh")) {
            trackKeyword("joke");
            return getJoke();
        }

        // --- Motivational ---
        if (containsAny(input, "motivat", "inspire", "encourage", "quote", "wisdom")) {
            trackKeyword("motivation");
            return getMotivationalQuote();
        }

        // --- Default fallback ---
        trackKeyword("unknown");
        return pickRandom(DEFAULT_RESPONSES);
    }

    // ----------------------------------------------------------------
    // Utility Helpers
    // ----------------------------------------------------------------

    /**
     * Checks whether the input string contains ANY of the given keywords as substrings.
     * Suitable for multi-word phrases where substring matching is intentional.
     *
     * @param input    The normalised input string.
     * @param keywords One or more keyword strings to search for.
     * @return true if at least one keyword is found.
     */
    private boolean containsAny(String input, String... keywords) {
        for (String kw : keywords) {
            if (input.contains(kw)) return true;
        }
        return false;
    }

    /**
     * Checks whether the input contains ANY of the given keywords as whole words.
     * Uses regex word boundaries (\\b) so that "hi" does NOT match inside "internship".
     * This prevents false-positive greeting matches on topic keywords.
     *
     * @param input    The normalised input string.
     * @param keywords One or more whole-word keyword strings to check.
     * @return true if at least one keyword appears as a standalone word.
     */
    private boolean containsWholeWord(String input, String... keywords) {
        for (String kw : keywords) {
            // \b = word boundary; Pattern.quote() escapes special regex chars
            if (input.matches(".*\\b" + java.util.regex.Pattern.quote(kw) + "\\b.*")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Selects a random element from an array of strings.
     * This creates response variety so the chatbot does not feel repetitive.
     *
     * @param responses Array of possible response strings.
     * @return A randomly selected response.
     */
    private String pickRandom(String[] responses) {
        return responses[random.nextInt(responses.length)];
    }

    /**
     * Increments the frequency count for a given keyword.
     * This simulates a simple ML-like learning mechanism — topics asked
     * about more frequently are tracked and could be used to personalise
     * responses in a more advanced implementation.
     *
     * @param keyword The topic/category keyword to track.
     */
    private void trackKeyword(String keyword) {
        keywordFrequency.merge(keyword, 1, Integer::sum);
    }

    /**
     * Returns a formatted help menu listing all available chatbot commands.
     *
     * @return Multi-line help string.
     */
    private String buildHelpMenu() {
        return "📋 Here's what I can help you with:\n"
             + "   ┌──────────────────────────────────────────┐\n"
             + "   │  🗣️  Greetings  → 'hello', 'hi', 'hey'   │\n"
             + "   │  🤖  My Name    → 'who are you'           │\n"
             + "   │  🕐  Time       → 'what time is it'       │\n"
             + "   │  📅  Date       → 'what is today's date'  │\n"
             + "   │  🌤️  Weather    → 'how's the weather'     │\n"
             + "   │  ☕  Java       → 'tell me about java'    │\n"
             + "   │  🎓  Internship → 'internship info'       │\n"
             + "   │  🧠  AI/ML      → 'what is AI'            │\n"
             + "   │  😄  Sentiment  → 'i am happy/sad/angry'  │\n"
             + "   │  😂  Jokes      → 'tell me a joke'        │\n"
             + "   │  💬  Motivation → 'inspire me'            │\n"
             + "   │  ❓  Help       → 'help'                  │\n"
             + "   │  🚪  Exit       → 'exit' or 'bye'         │\n"
             + "   └──────────────────────────────────────────┘";
    }

    /**
     * Returns a programming-themed joke.
     *
     * @return A humorous string.
     */
    private String getJoke() {
        String[] jokes = {
            "😂 Why do Java developers wear glasses?\n   Because they don't C#!",
            "😂 Why did the programmer quit his job?\n   Because he didn't get arrays (a raise)!",
            "😂 A SQL query walks into a bar, walks up to two tables and asks...\n   'Can I join you?'",
            "😂 Why do programmers prefer dark mode?\n   Because light attracts bugs! 🐛",
            "😂 How many programmers does it take to change a light bulb?\n   None — that's a hardware problem!",
        };
        return pickRandom(jokes);
    }

    /**
     * Returns a motivational/inspirational quote.
     *
     * @return A quote string.
     */
    private String getMotivationalQuote() {
        String[] quotes = {
            "🌟 \"The only way to do great work is to love what you do.\" — Steve Jobs",
            "🌟 \"In the middle of every difficulty lies opportunity.\" — Albert Einstein",
            "🌟 \"It always seems impossible until it's done.\" — Nelson Mandela",
            "🌟 \"Code is like humor. When you have to explain it, it's bad.\" — Cory House",
            "🌟 \"First, solve the problem. Then, write the code.\" — John Johnson",
            "🌟 \"Programs must be written for people to read, and only incidentally for machines.\" — Harold Abelson",
        };
        return pickRandom(quotes);
    }

    // ----------------------------------------------------------------
    // Getters (Encapsulation)
    // ----------------------------------------------------------------

    /**
     * Returns the keyword frequency map — useful for analytics or ML features.
     *
     * @return An unmodifiable view of the frequency map.
     */
    public Map<String, Integer> getKeywordFrequency() {
        return Collections.unmodifiableMap(keywordFrequency);
    }

    /**
     * Returns the most frequently asked topic based on tracked keywords.
     *
     * @return The top topic as a string, or "none" if no data exists.
     */
    public String getTopTopic() {
        return keywordFrequency.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("none");
    }
}
