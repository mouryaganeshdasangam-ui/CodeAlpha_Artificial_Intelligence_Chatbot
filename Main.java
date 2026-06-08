import javax.swing.*;
import java.io.IOException;

/**
 * ============================================================
 * Main.java
 * ============================================================
 * The entry point for the Chinni AI Chatbot application.
 *
 * OOP Concepts Demonstrated:
 *  - Object Creation: Creates instances of Chatbot and UserInterface.
 *  - Encapsulation: Delegates all logic to specialised classes.
 *  - Composition: Wires together Chatbot, UserInterface (console),
 *    and optionally ChatbotGUI.
 *
 * Application Flow:
 *  1. Show startup banner.
 *  2. Ask user for their name (validation in UserInterface).
 *  3. Ask user to choose mode: Console or GUI.
 *  4. Load previous chat history if available.
 *  5. Run the selected mode's main loop.
 *  6. On exit: display session summary and save history to file.
 *
 * Execution:
 *  Compile: javac *.java
 *  Run    : java Main
 * ============================================================
 */
public class Main {

    /**
     * Application entry point.
     *
     * @param args Command-line arguments (not used).
     */
    public static void main(String[] args) {

        // ── Step 1: Create the UserInterface (handles console I/O)
        UserInterface ui = new UserInterface();

        // ── Step 2: Display the startup banner
        ui.printBanner();

        // ── Step 3: Get the user's name (with validation)
        String userName = ui.promptForUserName();

        // ── Step 4: Choose mode — Console or GUI
        System.out.println("\n  Choose your experience:");
        System.out.println("    [1] Console Mode  (text-based terminal)");
        System.out.println("    [2] GUI Mode      (Java Swing window)\n");
        System.out.print("  Enter 1 or 2: ");

        String modeChoice = ui.readUserInput().trim();

        if (modeChoice.equals("2")) {
            // ── GUI Mode ──
            ui.offerLoadHistory(userName);
            SwingUtilities.invokeLater(() -> {
                try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
                catch (Exception ignored) {}
                ChatbotGUI.create(userName);
            });

        } else {
            // ── Console Mode (default) ──
            runConsoleMode(userName, ui);
        }
    }

    /**
     * Runs the console-based chat loop.
     *
     * The loop:
     *  - Displays the input prompt.
     *  - Reads user input via Scanner (wrapped by UserInterface).
     *  - Validates input (empty check handled in Chatbot.processMessage).
     *  - Sends to Chatbot for processing.
     *  - Displays the response via UserInterface.
     *  - Repeats until chatbot.isRunning() returns false.
     *
     * @param userName The validated user name.
     * @param ui       The UserInterface instance for I/O.
     */
    private static void runConsoleMode(String userName, UserInterface ui) {

        // Create the chatbot object — OOP: instantiation
        Chatbot chatbot = new Chatbot(userName);

        // Offer to load previous history
        ui.offerLoadHistory(userName);

        System.out.println();

        // Display the personalised welcome message
        String welcomeMsg = chatbot.getWelcomeMessage();
        ui.printBotMessage(Chatbot.BOT_NAME, welcomeMsg, chatbot.getCurrentTimestamp());

        // ── Main Chat Loop ──
        while (chatbot.isRunning()) {

            // Prompt for user input
            ui.printInputPrompt();
            String userInput = ui.readUserInput();

            // Hidden 'analytics' command — prints the data science report
            if (userInput.trim().equalsIgnoreCase("analytics")) {
                AnalyticsEngine.get().printReport();
                continue;
            }

            // Display the user's message (with timestamp)
            ui.printUserMessage(userName, userInput, chatbot.getCurrentTimestamp());

            // Process the message through the chatbot's NLP pipeline
            String response = chatbot.processMessage(userInput);

            // Display the bot's response (with timestamp and voice cue)
            ui.printBotMessage(Chatbot.BOT_NAME, response, chatbot.getCurrentTimestamp());

            // Small pause for readability between exchanges
            try { Thread.sleep(80); } catch (InterruptedException ignored) {}
        }

        // ── Session End ──
        ui.printSessionSummary(chatbot.getSessionSummary());
        ui.saveHistoryToFile(chatbot.getConversationHistory(), userName);

        // Print data science analytics report and save CSV
        AnalyticsEngine.get().printReport();
        String csvFile = "analytics_" + userName + "_"
            + java.time.LocalDate.now() + ".csv";
        AnalyticsEngine.get().saveCSV(csvFile);

        ui.close();
    }
}
