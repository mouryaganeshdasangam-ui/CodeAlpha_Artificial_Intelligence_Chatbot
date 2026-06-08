import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================
 * Chatbot.java
 * ============================================================
 * The core Chatbot class — represents the chatbot entity itself.
 *
 * OOP Concepts Demonstrated:
 *  - Encapsulation: Private fields with controlled getters/setters.
 *  - Constructor: Initialises the chatbot with a name, version, and user name.
 *  - Composition: Contains a ResponseManager (HAS-A relationship).
 *  - Object State: Maintains running state, session start time, and history.
 *
 * Responsibilities:
 *  - Maintaining conversation history (ArrayList<String>).
 *  - Delegating NLP/response logic to ResponseManager.
 *  - Tracking session statistics (message count, session duration).
 *  - Providing message timestamping.
 * ============================================================
 */
public class Chatbot {

    // ----------------------------------------------------------------
    // Constants
    // ----------------------------------------------------------------

    /** Name of the chatbot. */
    public static final String BOT_NAME = "Chinni";

    /** Version identifier. */
    public static final String VERSION  = "1.0";

    /** Formatter used to timestamp each message in the conversation log. */
    private static final DateTimeFormatter TIMESTAMP_FMT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Formatter used for the shorter display timestamp shown in the UI. */
    private static final DateTimeFormatter DISPLAY_FMT =
        DateTimeFormatter.ofPattern("hh:mm:ss a");

    // ----------------------------------------------------------------
    // Fields (Encapsulation — all private)
    // ----------------------------------------------------------------

    /** The name of the human user. Set during initialisation. */
    private String userName;

    /** Tracks whether the chatbot session is active. */
    private boolean isRunning;

    /** Number of messages exchanged in this session. */
    private int messageCount;

    /** Timestamp when the session was started. */
    private final LocalDateTime sessionStartTime;

    /**
     * Conversation history stored as an ArrayList of formatted strings.
     * Each entry is in the format: [TIMESTAMP] Speaker: Message
     */
    private final ArrayList<String> conversationHistory;



    /**
     * The response manager that handles all NLP and response generation.
     * This is a composition (HAS-A) relationship.
     */
    private final ResponseManager responseManager;

    // ----------------------------------------------------------------
    // Constructor
    // ----------------------------------------------------------------

    /**
     * Constructs a new Chatbot instance with the given user name.
     * Initialises all state and prepares the chatbot for a new session.
     *
     * @param userName The name of the user interacting with the chatbot.
     */
    public Chatbot(String userName) {
        this.userName            = userName;
        this.isRunning           = true;
        this.messageCount        = 0;
        this.sessionStartTime    = LocalDateTime.now();
        this.conversationHistory = new ArrayList<>();

        this.responseManager     = new ResponseManager();
    }

    // ----------------------------------------------------------------
    // Core Public Methods
    // ----------------------------------------------------------------

    /**
     * Processes a single user message and returns the chatbot's reply.
     *
     * Steps:
     * 1. Validate the input (empty check).
     * 2. Check for exit commands.
     * 3. Log the user's message to history.
     * 4. Delegate to ResponseManager for NLP-driven reply.
     * 5. Log the bot's reply to history.
     * 6. Return the reply.
     *
     * @param userMessage Raw text entered by the user.
     * @return The chatbot's formatted response, or null if the session should end.
     */
    public String processMessage(String userMessage) {

        // Step 1: Validate input — reject blank messages
        if (userMessage == null || userMessage.trim().isEmpty()) {
            return "⚠️  Please enter a message. Type 'help' to see available commands.";
        }

        // Step 2: Check for exit intent
        String lower = userMessage.toLowerCase().trim();
        if (lower.equals("exit") || lower.equals("quit")
                || lower.equals("bye") || lower.equals("goodbye")) {
            isRunning = false;
            String farewell = responseManager.getResponse(userMessage);
            logMessage("You",    userMessage);
            logMessage(BOT_NAME, farewell);
            messageCount++;
            return farewell;
        }

        // Step 3: Log user message
        logMessage("You", userMessage);
        messageCount++;

        // Step 4: Get response from ResponseManager (NLP layer)
        String response = responseManager.getResponse(userMessage);

        // Step 5: Log bot response
        logMessage(BOT_NAME, response);

        return response;
    }

    /**
     * Generates and returns the welcome message displayed at session start.
     * Includes the user's name for personalised interaction.
     *
     * @return Formatted welcome string.
     */
    public String getWelcomeMessage() {
        String time = LocalDateTime.now().format(DISPLAY_FMT);
        String msg  = String.format(
            "Hello, %s! 👋 I'm %s (v%s), your AI-powered assistant.\n"
          + "   Session started at %s.\n"
          + "   Type 'help' to see what I can do, or just start chatting!",
            userName, BOT_NAME, VERSION, time
        );
        logMessage(BOT_NAME, msg);
        return msg;
    }

    /**
     * Generates a session summary — displayed when the session ends.
     * Shows total messages exchanged, top topic, and session duration.
     *
     * @return Formatted summary string.
     */
    public String getSessionSummary() {
        long seconds = java.time.Duration.between(sessionStartTime, LocalDateTime.now()).getSeconds();
        long mins    = seconds / 60;
        long secs    = seconds % 60;

        String topTopic = responseManager.getTopTopic();

        return String.format(
            "\n📊 Session Summary for %s:\n"
          + "   ├─ Messages Exchanged : %d\n"
          + "   ├─ Top Topic Asked    : %s\n"
          + "   ├─ Session Duration   : %d min %d sec\n"
          + "   └─ Session Started    : %s\n",
            userName,
            messageCount,
            topTopic,
            mins, secs,
            sessionStartTime.format(DISPLAY_FMT)
        );
    }

    // ----------------------------------------------------------------
    // Private Helpers
    // ----------------------------------------------------------------

    /**
     * Appends a timestamped entry to the conversation history ArrayList.
     *
     * @param speaker The speaker label ("You" or bot name).
     * @param message The message content.
     */
    private void logMessage(String speaker, String message) {
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FMT);
        String displayTs = LocalDateTime.now().format(DISPLAY_FMT);
        String entry     = String.format("[%s] %s: %s", timestamp, speaker, message);
        conversationHistory.add(entry);

    }

    // ----------------------------------------------------------------
    // Getters (Encapsulation)
    // ----------------------------------------------------------------

    /** @return The user's name. */
    public String getUserName() { return userName; }

    /** @param userName Updates the user's name mid-session. */
    public void setUserName(String userName) { this.userName = userName; }

    /** @return Whether the chatbot session is still active. */
    public boolean isRunning() { return isRunning; }

    /** @return Total number of messages exchanged this session. */
    public int getMessageCount() { return messageCount; }

    /** @return An unmodifiable view of the full conversation history. */
    public List<String> getConversationHistory() {
        return java.util.Collections.unmodifiableList(conversationHistory);
    }



    /** @return The ResponseManager for direct access if needed. */
    public ResponseManager getResponseManager() { return responseManager; }

    /** @return The session start timestamp. */
    public LocalDateTime getSessionStartTime() { return sessionStartTime; }

    /**
     * Returns the current timestamp as a display string.
     * Used by the UI to timestamp each user/bot message visually.
     *
     * @return Short timestamp string (hh:mm:ss a).
     */
    public String getCurrentTimestamp() {
        return LocalDateTime.now().format(DISPLAY_FMT);
    }
}
