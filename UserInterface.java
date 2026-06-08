import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

/**
 * ============================================================
 * UserInterface.java
 * ============================================================
 * Manages all console-based input/output and chat history File I/O.
 *
 * OOP Concepts Demonstrated:
 *  - Encapsulation: Scanner and file paths are private.
 *  - Single Responsibility: Only handles UI and I/O — not chatbot logic.
 *  - Abstraction: Callers use high-level methods like printBotMessage()
 *    without knowing about ANSI codes or formatting.
 *
 * Features:
 *  - Coloured ANSI terminal output for a rich console experience.
 *  - Voice simulation (text-based audio cues with Unicode symbols).
 *  - File I/O: saves full conversation history to a .txt file on exit.
 *  - Loads and displays previous session history on startup.
 *  - Validates user name input (must not be blank).
 * ============================================================
 */
public class UserInterface {

    // ----------------------------------------------------------------
    // ANSI Colour Codes (for coloured console output)
    // ----------------------------------------------------------------
    private static final String RESET   = "\u001B[0m";
    private static final String BOLD    = "\u001B[1m";
    private static final String CYAN    = "\u001B[36m";
    private static final String GREEN   = "\u001B[32m";
    private static final String YELLOW  = "\u001B[33m";
    private static final String RED     = "\u001B[31m";
    private static final String BLUE    = "\u001B[34m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String WHITE   = "\u001B[37m";
    private static final String DIM     = "\u001B[2m";

    // ----------------------------------------------------------------
    // File I/O Constants
    // ----------------------------------------------------------------

    /** Directory where chat history files are saved. */
    private static final String HISTORY_DIR      = "chat_history";

    /** File name pattern: history_<UserName>.txt */
    private static final String HISTORY_FILE_FMT = "history_%s.txt";

    // ----------------------------------------------------------------
    // Fields
    // ----------------------------------------------------------------

    /** Scanner used for all user keyboard input. */
    private final Scanner scanner;

    /** Whether ANSI colours are supported by the current terminal. */
    private final boolean colourEnabled;

    /**
     * Real TTS engine for console mode voice output.
     * Speaks bot responses aloud using Windows System.Speech.
     */
    private final VoiceEngine voice;

    // ----------------------------------------------------------------
    // Constructor
    // ----------------------------------------------------------------

    /**
     * Constructs a new UserInterface.
     * Auto-detects ANSI colour support based on OS and environment variable.
     */
    public UserInterface() {
        this.scanner = new Scanner(System.in);
        // Enable colour on non-Windows systems; on Windows, only if WT_SESSION is set (Windows Terminal)
        String os = System.getProperty("os.name", "").toLowerCase();
        this.colourEnabled = !os.contains("win") || System.getenv("WT_SESSION") != null
                             || System.getenv("TERM_PROGRAM") != null;
        // Initialise voice engine (enabled by default)
        this.voice = new VoiceEngine(true);
    }

    // ----------------------------------------------------------------
    // Public UI Methods
    // ----------------------------------------------------------------

    /**
     * Prints the main ASCII-art banner on application startup.
     * Includes chatbot name, version, and project attribution.
     */
    public void printBanner() {
        System.out.println(colour(CYAN + BOLD));
        System.out.println("  ╔══════════════════════════════════════════════════════╗");
        System.out.println("  ║           CHINNI — AI CHATBOT  v1.0                 ║");
        System.out.println("  ║       Powered by Java & Hybrid NLP (ML + Rules)      ║");
        System.out.println("  ║            Code Alpha Internship Project            ║");
        System.out.println("  ╚══════════════════════════════════════════════════════╝");
        System.out.println(colour(RESET));
        System.out.println(colour(DIM) + "  " + "─".repeat(56) + colour(RESET));
    }

    /**
     * Asks the user to enter their name, validates the input,
     * and returns the validated name.
     * Demonstrates input validation: empty inputs are rejected.
     *
     * @return A non-blank user name string.
     */
    public String promptForUserName() {
        System.out.println(colour(YELLOW + BOLD) + "\n  👤 Please enter your name to get started:" + colour(RESET));
        String name = "";
        while (name.trim().isEmpty()) {
            System.out.print(colour(GREEN + "  > " + RESET));
            name = scanner.nextLine();
            if (name.trim().isEmpty()) {
                printWarning("Name cannot be empty. Please enter your name.");
            }
        }
        return name.trim();
    }

    /**
     * Asks whether the user wants to load a previous chat history file.
     * If yes and the file exists, the history is displayed.
     *
     * @param userName The user's name (used to locate the history file).
     */
    public void offerLoadHistory(String userName) {
        String filePath = getHistoryFilePath(userName);
        File   file     = new File(filePath);

        if (!file.exists()) {
            System.out.println(colour(DIM) + "\n  ℹ️  No previous chat history found for " + userName + "." + colour(RESET));
            return;
        }

        System.out.println(colour(YELLOW) + "\n  📂 Previous chat history found for " + userName + "." + colour(RESET));
        System.out.print(colour(GREEN) + "  Load previous history? (yes/no): " + colour(RESET));
        String answer = scanner.nextLine().trim().toLowerCase();

        if (answer.equals("yes") || answer.equals("y")) {
            displayHistoryFromFile(filePath);
        }
    }

    /**
     * Prints a message from the user in the chat UI.
     * Displays the username, timestamp, and message content.
     *
     * @param userName  The user's display name.
     * @param message   The user's typed message.
     * @param timestamp The time the message was sent.
     */
    public void printUserMessage(String userName, String message, String timestamp) {
        System.out.println();
        System.out.println(colour(BLUE + BOLD) + "  👤 " + userName + colour(RESET)
                         + colour(DIM) + " [" + timestamp + "]" + colour(RESET));
        System.out.println(colour(WHITE) + "     " + message + colour(RESET));
    }

    /**
     * Prints a message from the bot in the chat UI.
     * Displays the bot name, timestamp, and multi-line formatted response.
     *
     * @param botName   The bot's display name.
     * @param response  The bot's response text (may be multi-line).
     * @param timestamp The time the response was generated.
     */
    public void printBotMessage(String botName, String response, String timestamp) {
        System.out.println();
        System.out.println(colour(MAGENTA + BOLD) + "  🤖 " + botName + colour(RESET)
                         + colour(DIM) + " [" + timestamp + "]" + colour(RESET));

        // Indent each line of a multi-line response
        String[] lines = response.split("\n");
        for (String line : lines) {
            System.out.println(colour(CYAN) + "     " + line + colour(RESET));
        }

        // Speak the response aloud via TTS (non-blocking background thread)
        voice.speak(response);

        // Visual TTS status cue
        simulateVoiceOutput();

        System.out.println(colour(DIM) + "  " + "─".repeat(56) + colour(RESET));
    }

    /**
     * Displays an inline typing animation to simulate the bot "thinking".
     * Voice simulation for input: displays a microphone cue before user prompt.
     */
    public void printInputPrompt() {
        simulateVoiceInput();
        System.out.print(colour(GREEN + BOLD) + "\n  You » " + colour(RESET));
    }

    /**
     * Prints a warning / error message in red.
     *
     * @param message The warning text.
     */
    public void printWarning(String message) {
        System.out.println(colour(RED) + "\n  ⚠️  " + message + colour(RESET));
    }

    /**
     * Prints the session summary to the console.
     *
     * @param summary The formatted summary string from Chatbot.getSessionSummary().
     */
    public void printSessionSummary(String summary) {
        System.out.println(colour(YELLOW + BOLD));
        System.out.println("  ╔══════════════════════════════════════════════════════╗");
        System.out.println("  ║                   SESSION ENDED                     ║");
        System.out.println("  ╚══════════════════════════════════════════════════════╝");
        System.out.println(colour(RESET));
        System.out.println(colour(CYAN) + summary + colour(RESET));
    }

    /**
     * Saves the conversation history to a timestamped .txt file in the
     * chat_history/ directory. Demonstrates File I/O with BufferedWriter.
     *
     * @param history  List of history entries from Chatbot.getConversationHistory().
     * @param userName The user's name (used for the file name).
     */
    public void saveHistoryToFile(List<String> history, String userName) {
        try {
            // Create history directory if it does not exist
            Files.createDirectories(Paths.get(HISTORY_DIR));

            String filePath = getHistoryFilePath(userName);

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, true))) {
                writer.write("=" .repeat(60));
                writer.newLine();
                writer.write("  CHINNI Chatbot — Session Log");
                writer.newLine();
                writer.write("  User    : " + userName);
                writer.newLine();
                writer.write("  Saved at: " + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                writer.newLine();
                writer.write("=" .repeat(60));
                writer.newLine();

                for (String entry : history) {
                    writer.write(entry);
                    writer.newLine();
                }

                writer.write("-".repeat(60));
                writer.newLine();
                writer.newLine();
            }

            System.out.println(colour(GREEN) + "\n  💾 Chat history saved to: " + filePath + colour(RESET));

        } catch (IOException e) {
            printWarning("Could not save chat history: " + e.getMessage());
        }
    }

    /**
     * Reads a line of text from the user via Scanner.
     * Returns an empty string if the scanner has no more input.
     *
     * @return The user's input string (raw, unprocessed).
     */
    public String readUserInput() {
        if (scanner.hasNextLine()) {
            return scanner.nextLine();
        }
        return "";
    }

    /**
     * Closes the Scanner and shuts down the TTS engine to release system resources.
     * Should be called when the session ends.
     */
    public void close() {
        voice.shutdown();
        scanner.close();
    }

    // ----------------------------------------------------------------
    // Private Helpers
    // ----------------------------------------------------------------

    /**
     * Returns the file path for a user's chat history file.
     *
     * @param userName The user's name.
     * @return Full relative file path string.
     */
    private String getHistoryFilePath(String userName) {
        // Sanitise the username to make it safe for file names
        String safeName = userName.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        return HISTORY_DIR + File.separator + String.format(HISTORY_FILE_FMT, safeName);
    }

    /**
     * Reads and displays a saved history file line by line.
     *
     * @param filePath The path to the history file.
     */
    private void displayHistoryFromFile(String filePath) {
        System.out.println(colour(DIM) + "\n  --- Previous Chat History ---" + colour(RESET));
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(colour(DIM) + "  " + line + colour(RESET));
            }
        } catch (IOException e) {
            printWarning("Could not load history: " + e.getMessage());
        }
        System.out.println(colour(DIM) + "  --- End of History ---\n" + colour(RESET));
    }

    /**
     * Applies ANSI colour codes if colour is enabled; otherwise returns empty.
     *
     * @param code The ANSI escape code(s) to apply.
     * @return The code string if colour is enabled, or an empty string.
     */
    private String colour(String code) {
        return colourEnabled ? code : "";
    }

    /**
     * Simulates voice INPUT — displays a microphone symbol cue.
     * In a real implementation, this would trigger a speech-to-text API.
     */
    private void simulateVoiceInput() {
        System.out.print(colour(DIM) + " 🎙️ " + colour(RESET));
    }

    /**
     * Simulates voice OUTPUT — actually speaks the last bot response aloud
     * via the Windows TTS engine. Falls back to a visual cue if TTS is off.
     * In a production app, this would use a cloud TTS API (e.g. Google, Azure).
     */
    private void simulateVoiceOutput() {
        // The cue text depends on whether TTS is active
        String cue = voice.isEnabled() ? "     🔊 [Speaking...]" : "     🔇 [Voice muted]";
        System.out.println(colour(DIM) + cue + colour(RESET));
    }

    /**
     * Speaks the given text using the TTS engine.
     * Called from {@link UserInterface#printBotMessage} after displaying text.
     *
     * @param text The bot response to speak aloud.
     */
    public void speakText(String text) {
        voice.speak(text);
    }

    /**
     * Returns the VoiceEngine for external control (e.g. mute toggle in console).
     *
     * @return The VoiceEngine instance.
     */
    public VoiceEngine getVoiceEngine() {
        return voice;
    }
}
