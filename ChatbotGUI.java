import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.text.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ============================================================
 * ChatbotGUI.java
 * ============================================================
 * A fully functional Java Swing graphical user interface for the
 * Chinni AI Chatbot. Provides a modern, chat-application-style layout.
 *
 * OOP Concepts Demonstrated:
 *  - Inheritance: ChatbotGUI extends JFrame (IS-A JFrame).
 *  - Composition: Contains a Chatbot (HAS-A relationship).
 *  - Event-Driven Programming: ActionListeners for button and key events.
 *  - Encapsulation: All Swing components are private; controlled via methods.
 *
 * Features:
 *  - Scrollable chat display with alternating message colours.
 *  - Emoji and Unicode support (renders via system fonts).
 *  - Send button and Enter-key support.
 *  - Session stats sidebar.
 *  - Save history button.
 * ============================================================
 */
/**
 * Suppresses all [serial] warnings on this class.
 * ChatbotGUI is a Swing window that is never serialised;
 * the annotation is the standard idiom for non-serialisable JFrame subclasses.
 */
@SuppressWarnings("serial")
public class ChatbotGUI extends JFrame {

    // ----------------------------------------------------------------
    // Colour Palette (Dark Modern Theme)
    // ----------------------------------------------------------------
    private static final Color BG_DARK       = new Color(18,  18,  28);
    private static final Color BG_PANEL      = new Color(28,  28,  45);
    private static final Color BG_INPUT      = new Color(35,  35,  55);
    private static final Color ACCENT_PURPLE = new Color(130, 80,  255);
    private static final Color ACCENT_CYAN   = new Color(0,   220, 220);
    @SuppressWarnings("unused")
    private static final Color USER_BUBBLE   = new Color(45,  85,  160);
    @SuppressWarnings("unused")
    private static final Color BOT_BUBBLE    = new Color(40,  45,  70);
    private static final Color TEXT_WHITE    = new Color(240, 240, 250);
    private static final Color TEXT_DIM      = new Color(140, 140, 165);
    private static final Color TEXT_YELLOW   = new Color(255, 210, 80);

    // ----------------------------------------------------------------
    // Swing Components
    private JTextPane   chatDisplay;
    private JTextField  inputField;
    private JButton     sendButton;
    private JButton     saveButton;
    private JButton     clearButton;
    private JLabel      statsLabel;
    private JLabel      statusLabel;
    /** Marked transient: StyledDocument is not serialisable. */
    private transient StyledDocument doc;

    /** Voice toggle button — label flips between 🔊 and 🔇. */
    private JButton     voiceButton;
    /** Mic input button — triggers Windows STT when clicked. */
    private JButton     micButton;
    /** Slider to adjust TTS speech rate in real time (-5 to +5). */
    private JSlider     rateSlider;
    /** Rate label shows the current slider value. */
    private JLabel      rateLabel;

    // ----------------------------------------------------------------
    // Chatbot Core (Composition)
    // ----------------------------------------------------------------
    /**
     * These fields hold non-serialisable objects. Because they are final,
     * Java's default serialisation mechanism already excludes them from
     * the serialised form, so 'transient' is intentionally omitted here.
     * The class itself should never be serialised; serialVersionUID is
     * declared only to satisfy the compiler's [serial] requirement.
     */
    private final Chatbot       chatbot;
    private final UserInterface ui;
    private int                 messageCount = 0;

    /**
     * VoiceEngine provides real Windows TTS output.
     * Enabled by default; user can mute via the sidebar toggle button.
     */
    private final VoiceEngine voice;

    // ----------------------------------------------------------------
    // Timestamp formatter
    // ----------------------------------------------------------------
    private static final DateTimeFormatter TIME_FMT =
        DateTimeFormatter.ofPattern("hh:mm a");

    // ----------------------------------------------------------------
    // Constructor
    // ----------------------------------------------------------------

    /**
     * Constructs the ChatbotGUI window (without making it visible).
     * Use {@link #create(String)} to build and display the window safely.
     *
     * <p>The constructor deliberately does NOT call {@code setVisible(true)}
     * or any method that references {@code this} polymorphically, avoiding
     * the [this-escape] compiler warning.</p>
     *
     * @param userName The validated user name collected before launching.
     */
    private ChatbotGUI(String userName) {
        super("Chinni AI Chatbot — " + userName);

        this.chatbot = new Chatbot(userName);
        this.ui      = new UserInterface();
        this.voice   = new VoiceEngine(true);  // TTS enabled by default

        // Build all components and layout (no 'this' escape risk here)
        initComponents();
        applyLayout();
        applyStyles();
        attachListeners();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 680);
        setMinimumSize(new Dimension(700, 500));
        setLocationRelativeTo(null); // Centre on screen
    }

    /**
     * Static factory method — creates, initialises, and shows the GUI.
     * Separating construction from display eliminates the [this-escape]
     * warning that occurs when {@code setVisible()} or subclass-overridable
     * methods are called from inside a constructor.
     *
     * @param userName The user's name.
     */
    public static void create(String userName) {
        ChatbotGUI window = new ChatbotGUI(userName);
        // Only make the window visible AFTER construction is fully complete
        window.setVisible(true);
        // Display welcome message after 'this' is fully initialised
        window.appendBotMessage(window.chatbot.getWelcomeMessage());
    }

    // ----------------------------------------------------------------
    // Component Initialisation
    // ----------------------------------------------------------------

    /** Initialises all Swing component instances. */
    private void initComponents() {
        chatDisplay = new JTextPane();
        chatDisplay.setEditable(false);
        doc = chatDisplay.getStyledDocument();

        inputField  = new JTextField();
        inputField.putClientProperty("caretWidth", 2);

        sendButton  = new JButton("Send  ➤");
        saveButton  = new JButton("💾 Save");
        clearButton = new JButton("🗑️ Clear");
        statsLabel  = new JLabel("Messages: 0");
        statusLabel = new JLabel("● Connected");

        // Voice controls
        voiceButton = new JButton("🔊 Voice: ON");
        micButton   = new JButton("🎤");
        micButton.setToolTipText("Click to speak (up to 6 seconds)");
        micButton.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
        rateSlider  = new JSlider(-5, 5, 1);
        rateSlider.setMajorTickSpacing(5);
        rateSlider.setPaintTicks(true);
        rateSlider.setSnapToTicks(false);
        rateSlider.setToolTipText("Speech Rate: -5 (slow) to +5 (fast)");
        rateLabel   = new JLabel("Rate: 1", JLabel.CENTER);
    }

    /** Assembles the layout using BorderLayout and BoxLayout sub-panels. */
    private void applyLayout() {

        // ── Header Bar ──
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_PANEL);
        header.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JLabel titleLabel = new JLabel("🤖  Chinni AI Chatbot");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(ACCENT_CYAN);

        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(80, 220, 100));

        header.add(titleLabel,  BorderLayout.WEST);
        header.add(statusLabel, BorderLayout.EAST);

        // ── Chat Scroll Pane ──
        JScrollPane scrollPane = new JScrollPane(chatDisplay);
        scrollPane.setBorder(null);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        // ── Input Bar ──
        JPanel inputBar = new JPanel(new BorderLayout(10, 0));
        inputBar.setBackground(BG_INPUT);
        inputBar.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        inputField.setPreferredSize(new Dimension(0, 42));

        // Mic button on the left, send button on the right
        micButton.setPreferredSize(new Dimension(44, 42));
        inputBar.add(micButton,   BorderLayout.WEST);
        inputBar.add(inputField,  BorderLayout.CENTER);
        inputBar.add(sendButton,  BorderLayout.EAST);

        // ── Sidebar ──
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(BG_PANEL);
        sidebar.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));
        sidebar.setPreferredSize(new Dimension(160, 0));

        JLabel sideTitle = new JLabel("SESSION INFO");
        sideTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        sideTitle.setForeground(TEXT_DIM);
        sideTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        statsLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        statsLabel.setForeground(TEXT_WHITE);
        statsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JSeparator sep1 = new JSeparator();
        sep1.setMaximumSize(new Dimension(140, 1));
        sep1.setForeground(new Color(60, 60, 90));

        saveButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        saveButton.setMaximumSize(new Dimension(130, 36));

        clearButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        clearButton.setMaximumSize(new Dimension(130, 36));

        JLabel helpHint = new JLabel("<html><center>Type <b>help</b><br>for commands</center></html>");
        helpHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        helpHint.setForeground(TEXT_DIM);
        helpHint.setAlignmentX(Component.CENTER_ALIGNMENT);

        sidebar.add(sideTitle);
        sidebar.add(Box.createVerticalStrut(10));
        sidebar.add(statsLabel);
        sidebar.add(Box.createVerticalStrut(14));
        sidebar.add(sep1);
        sidebar.add(Box.createVerticalStrut(14));
        sidebar.add(saveButton);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(clearButton);
        sidebar.add(Box.createVerticalStrut(8));

        // ── Voice Controls ──
        JSeparator sep2 = new JSeparator();
        sep2.setMaximumSize(new Dimension(140, 1));
        sep2.setForeground(new Color(60, 60, 90));
        sidebar.add(sep2);
        sidebar.add(Box.createVerticalStrut(10));

        JLabel voiceTitle = new JLabel("VOICE OUTPUT");
        voiceTitle.setFont(new Font("Segoe UI", Font.BOLD, 10));
        voiceTitle.setForeground(TEXT_DIM);
        voiceTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        sidebar.add(voiceTitle);
        sidebar.add(Box.createVerticalStrut(8));

        voiceButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        voiceButton.setMaximumSize(new Dimension(130, 34));
        sidebar.add(voiceButton);
        sidebar.add(Box.createVerticalStrut(8));

        rateLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        rateLabel.setForeground(TEXT_DIM);
        rateLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        rateLabel.setMaximumSize(new Dimension(130, 20));
        sidebar.add(rateLabel);
        sidebar.add(Box.createVerticalStrut(4));

        rateSlider.setBackground(BG_PANEL);
        rateSlider.setForeground(TEXT_DIM);
        rateSlider.setAlignmentX(Component.CENTER_ALIGNMENT);
        rateSlider.setMaximumSize(new Dimension(130, 36));
        sidebar.add(rateSlider);

        sidebar.add(Box.createVerticalGlue());
        sidebar.add(helpHint);

        // ── Root Layout ──
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_DARK);
        root.add(header,    BorderLayout.NORTH);
        root.add(scrollPane, BorderLayout.CENTER);
        root.add(inputBar,   BorderLayout.SOUTH);
        root.add(sidebar,    BorderLayout.EAST);

        setContentPane(root);
    }

    /** Applies custom colours and fonts to all components. */
    private void applyStyles() {
        chatDisplay.setBackground(BG_DARK);
        chatDisplay.setForeground(TEXT_WHITE);
        chatDisplay.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        inputField.setBackground(new Color(48, 48, 72));
        inputField.setForeground(TEXT_WHITE);
        inputField.setCaretColor(ACCENT_CYAN);
        inputField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(80, 80, 120), 1, true),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));

        styleButton(sendButton,  ACCENT_PURPLE,             TEXT_WHITE);
        styleButton(saveButton,  new Color(40, 90, 60),     TEXT_WHITE);
        styleButton(clearButton, new Color(80, 40, 40),     TEXT_WHITE);
        styleButton(voiceButton, new Color(30, 80, 80),     ACCENT_CYAN);
        styleButton(micButton,   new Color(50, 40, 90),     new Color(200, 160, 255));
        micButton.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));

        rateSlider.setOpaque(false);
    }

    /**
     * Styles a JButton with a given background and foreground.
     *
     * @param btn Button to style.
     * @param bg  Background colour.
     * @param fg  Foreground (text) colour.
     */
    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
    }

    // ----------------------------------------------------------------
    // Event Listeners
    // ----------------------------------------------------------------

    /** Attaches event listeners to buttons and the input field. */
    private void attachListeners() {
        // Send on button click
        sendButton.addActionListener(e -> handleSend());

        // Send on Enter key press
        inputField.addActionListener(e -> handleSend());

        // Save history
        saveButton.addActionListener(e -> {
            ui.saveHistoryToFile(chatbot.getConversationHistory(), chatbot.getUserName());
            JOptionPane.showMessageDialog(this, "Chat history saved to chat_history/ folder.",
                "Saved", JOptionPane.INFORMATION_MESSAGE);
        });

        // Clear chat display
        clearButton.addActionListener(e -> {
            try { doc.remove(0, doc.getLength()); } catch (BadLocationException ex) { /* ignore */ }
        });

        // Voice toggle: flip enabled state and update button label
        voiceButton.addActionListener(e -> {
            boolean nowOn = !voice.isEnabled();
            voice.setEnabled(nowOn);
            voiceButton.setText(nowOn ? "🔊 Voice: ON" : "🔇 Voice: OFF");
            styleButton(voiceButton,
                nowOn ? new Color(30, 80, 80) : new Color(60, 40, 40),
                nowOn ? ACCENT_CYAN : TEXT_DIM);
        });

        // Rate slider: update VoiceEngine rate in real time
        rateSlider.addChangeListener(e -> {
            int val = rateSlider.getValue();
            voice.setRate(val);
            rateLabel.setText("Rate: " + (val > 0 ? "+" : "") + val);
        });

        // Mic button: start voice recognition on a background thread
        micButton.addActionListener(e -> {
            micButton.setText("🔴");
            micButton.setBackground(new Color(220, 80, 80));
            micButton.setEnabled(false);
            inputField.setEnabled(false);
            inputField.setText("🎙️  Listening for up to 6 seconds...");

            // SwingWorker keeps the EDT responsive while PowerShell runs
            new javax.swing.SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() {
                    return voice.listenOnce(6);
                }

                @Override
                protected void done() {
                    try {
                        String recognised = get();
                        if (recognised != null && !recognised.isBlank()) {
                            inputField.setText(recognised);
                            handleSend();     // auto-send the recognised text
                        } else {
                            inputField.setText("");
                            inputField.setToolTipText("Nothing heard — try again");
                        }
                    } catch (Exception ex) {
                        inputField.setText("");
                    } finally {
                        micButton.setText("🎤");
                        micButton.setBackground(new Color(50, 40, 90));
                        micButton.setEnabled(true);
                        inputField.setEnabled(true);
                        inputField.requestFocusInWindow();
                    }
                }
            }.execute();
        });

        // Window close — save history and shut down TTS
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                voice.shutdown();
                ui.saveHistoryToFile(chatbot.getConversationHistory(), chatbot.getUserName());
            }
        });
    }

    // ----------------------------------------------------------------
    // Message Handling
    // ----------------------------------------------------------------

    /**
     * Reads the input field, sends to chatbot, and displays both the
     * user message and bot response in the chat pane.
     */
    private void handleSend() {
        String userText = inputField.getText().trim();
        if (userText.isEmpty()) return;

        inputField.setText("");
        messageCount++;
        statsLabel.setText("Messages: " + messageCount);

        // Display user message
        appendUserMessage(chatbot.getUserName(), userText);

        // Get bot response and display it
        String response = chatbot.processMessage(userText);
        appendBotMessage(response);

        // Scroll to bottom
        chatDisplay.setCaretPosition(doc.getLength());

        // Check exit condition
        if (!chatbot.isRunning()) {
            appendSystemMessage(chatbot.getSessionSummary());
            inputField.setEnabled(false);
            sendButton.setEnabled(false);
        }
    }

    /**
     * Appends a user message bubble to the chat pane.
     *
     * @param name    User display name.
     * @param message User message content.
     */
    private void appendUserMessage(String name, String message) {
        String time = LocalDateTime.now().format(TIME_FMT);
        appendStyledText("\n  👤 " + name + "  ", "label_user");
        appendStyledText("[" + time + "]\n", "timestamp");
        appendStyledText("     " + message + "\n", "user_msg");
        appendStyledText("  " + "─".repeat(50) + "\n", "divider");
    }

    /**
     * Appends a bot message bubble to the chat pane.
     *
     * @param response Bot response content.
     */
    private void appendBotMessage(String response) {
        String time = LocalDateTime.now().format(TIME_FMT);
        appendStyledText("\n  🤖 Chinni  ", "label_bot");
        appendStyledText("[" + time + "]\n", "timestamp");
        for (String line : response.split("\n")) {
            appendStyledText("     " + line + "\n", "bot_msg");
        }
        // Determine voice label based on TTS state
        String voiceCue = voice.isEnabled()
            ? "     🔊 [Speaking...]"
            : "     🔇 [Voice muted]";
        appendStyledText(voiceCue + "\n", "voice_cue");
        appendStyledText("  " + "─".repeat(50) + "\n", "divider");

        // Speak the response on the background TTS thread (non-blocking)
        voice.speak(response);
    }

    /**
     * Appends a system-level message (e.g. session summary) to the chat pane.
     *
     * @param text The system message content.
     */
    private void appendSystemMessage(String text) {
        appendStyledText("\n" + text + "\n", "system_msg");
    }

    /**
     * Appends styled text to the StyledDocument, creating named styles
     * on-the-fly if they don't already exist.
     *
     * @param text      The text content to append.
     * @param styleName The logical style name.
     */
    private void appendStyledText(String text, String styleName) {
        Style style = doc.getStyle(styleName);
        if (style == null) {
            style = doc.addStyle(styleName, null);
            switch (styleName) {
                case "label_user" -> {
                    StyleConstants.setForeground(style, new Color(130, 180, 255));
                    StyleConstants.setBold(style, true);
                    StyleConstants.setFontSize(style, 13);
                }
                case "label_bot" -> {
                    StyleConstants.setForeground(style, ACCENT_CYAN);
                    StyleConstants.setBold(style, true);
                    StyleConstants.setFontSize(style, 13);
                }
                case "user_msg" -> {
                    StyleConstants.setForeground(style, TEXT_WHITE);
                    StyleConstants.setFontSize(style, 14);
                }
                case "bot_msg" -> {
                    StyleConstants.setForeground(style, new Color(200, 230, 255));
                    StyleConstants.setFontSize(style, 14);
                }
                case "timestamp" -> {
                    StyleConstants.setForeground(style, TEXT_DIM);
                    StyleConstants.setItalic(style, true);
                    StyleConstants.setFontSize(style, 11);
                }
                case "voice_cue" -> {
                    StyleConstants.setForeground(style, new Color(100, 100, 130));
                    StyleConstants.setFontSize(style, 11);
                    StyleConstants.setItalic(style, true);
                }
                case "divider" -> {
                    StyleConstants.setForeground(style, new Color(50, 50, 75));
                    StyleConstants.setFontSize(style, 10);
                }
                case "system_msg" -> {
                    StyleConstants.setForeground(style, TEXT_YELLOW);
                    StyleConstants.setFontSize(style, 12);
                    StyleConstants.setBold(style, true);
                }
            }
        }
        try {
            doc.insertString(doc.getLength(), text, style);
        } catch (BadLocationException e) {
            // BadLocationException should never occur here because we always
            // insert at doc.getLength(), which is always a valid position.
            System.err.println("[Chinni] Unexpected document insert error: " + e.getMessage());
        }
    }
}
