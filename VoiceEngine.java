import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * ============================================================
 * VoiceEngine.java
 * ============================================================
 * Provides real Text-to-Speech (TTS) output using the Windows
 * built-in Speech Synthesis API (System.Speech.Synthesis),
 * invoked via a PowerShell subprocess — no external JARs needed.
 *
 * OOP Concepts Demonstrated:
 *  - Encapsulation: All TTS state is private; controlled via clean API.
 *  - Single Responsibility: Only handles speech output logic.
 *  - Thread Safety: Speech runs on a dedicated single-thread executor
 *    so it never blocks the Swing EDT or console loop.
 *
 * How it works:
 *  Java  →  ProcessBuilder  →  powershell.exe  →  SpeechSynthesizer
 *  Each speak() call queues a PowerShell command on a background thread.
 *  Consecutive calls cancel the previous speech (interrupt) and start
 *  fresh, so the chatbot always speaks the latest response.
 *
 * Supported platforms: Windows 7 and later (System.Speech is built-in).
 * ============================================================
 */
public class VoiceEngine {

    // ----------------------------------------------------------------
    // Constants
    // ----------------------------------------------------------------

    /**
     * Rate range: -10 (very slow) to +10 (very fast). Default 1 = natural pace.
     * SpeechSynthesizer.Rate maps: -10=0.5x, 0=1x, 10=3x speed.
     */
    private static final int DEFAULT_RATE   = 1;

    /**
     * Volume range: 0 (silent) to 100 (max). Default 90.
     */
    private static final int DEFAULT_VOLUME = 90;

    // ----------------------------------------------------------------
    // Voice Gender Enum
    // ----------------------------------------------------------------

    /**
     * Maps to System.Speech.Synthesis.VoiceGender values.
     * FEMALE selects voices like Microsoft Zira (en-US) or Hazel (en-GB).
     * MALE   selects voices like Microsoft David (en-US) or George (en-GB).
     * NEUTRAL lets Windows pick whatever is installed and available.
     */
    public enum Gender {
        FEMALE("Female"),
        MALE("Male"),
        NEUTRAL("Neutral");

        /** The exact VoiceGender enum name used in the PowerShell command. */
        final String psName;

        Gender(String psName) { this.psName = psName; }
    }

    /**
     * Pattern to strip emoji / non-ASCII characters before speaking.
     * Emojis are not pronounceable and would be skipped or cause TTS errors.
     */
    private static final Pattern EMOJI_PATTERN = Pattern.compile(
        "[^\\x00-\\x7F]|[\\p{So}\\p{Sm}\\p{Sk}\\p{Sc}]"
    );

    /**
     * Pattern to strip ANSI escape sequences (colour codes) from console text.
     */
    private static final Pattern ANSI_PATTERN = Pattern.compile(
        "\u001B\\[[;\\d]*m"
    );

    /**
     * Pattern to strip box-drawing and other Unicode line art characters.
     */
    private static final Pattern BOX_PATTERN = Pattern.compile(
        "[\\u2500-\\u257F\\u2502\\u250C\\u2510\\u2514\\u2518\\u251C\\u2524\\u252C\\u2534\\u253C]+"
    );

    // ----------------------------------------------------------------
    // Fields
    // ----------------------------------------------------------------

    /** Whether TTS is currently enabled. Can be toggled at runtime. */
    private volatile boolean enabled;

    /** Speech rate (-10 to +10). */
    private volatile int rate;

    /** Speech volume (0–100). */
    private volatile int volume;

    /**
     * The gender of the TTS voice.
     * Defaults to FEMALE so Chinni AI sounds like a female assistant.
     */
    private volatile Gender gender;

    /**
     * Single-thread executor ensures speech requests are processed
     * sequentially on a dedicated daemon thread — never blocks the UI.
     */
    private final ExecutorService executor;

    /**
     * Tracks the currently running speech task so it can be cancelled
     * when a new message arrives (stop previous, speak new).
     */
    private Future<?> currentTask;

    /**
     * Tracks the currently running PowerShell process so it can be
     * forcibly killed when speech is interrupted.
     */
    private Process currentProcess;

    /** Lock object for process access from multiple threads. */
    private final Object processLock = new Object();

    // ----------------------------------------------------------------
    // Constructor
    // ----------------------------------------------------------------

    /**
     * Constructs a VoiceEngine with default settings.
     * Defaults to a FEMALE voice so Chinni AI sounds like a female assistant.
     *
     * @param enabled Whether to start with TTS on (true) or muted (false).
     */
    public VoiceEngine(boolean enabled) {
        this.enabled = enabled;
        this.rate    = DEFAULT_RATE;
        this.volume  = DEFAULT_VOLUME;
        this.gender  = Gender.FEMALE;  // ← Female voice by default

        // Daemon thread: dies automatically when the JVM exits
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Chinni-TTS-Thread");
            t.setDaemon(true);
            return t;
        });
    }

    // ----------------------------------------------------------------
    // Public API
    // ----------------------------------------------------------------

    /**
     * Speaks the given text aloud using Windows TTS.
     *
     * Steps:
     * 1. Stop any currently playing speech.
     * 2. Clean the text (remove emojis, ANSI codes, box-drawing chars).
     * 3. Submit a PowerShell TTS command to the background executor.
     *
     * Calling this method is non-blocking — it returns immediately.
     * If TTS is disabled, this method does nothing.
     *
     * @param text The raw response text to speak.
     */
    public void speak(String text) {
        if (!enabled || text == null || text.isBlank()) return;

        // Stop any ongoing speech immediately
        stopCurrentSpeech();

        String clean = sanitise(text);
        if (clean.isBlank()) return;

        // Submit to the single-thread executor (non-blocking for caller)
        currentTask = executor.submit(() -> runTTS(clean));
    }

    /**
     * Immediately stops any currently playing speech.
     * Kills the PowerShell subprocess if it is still running.
     */
    public void stop() {
        stopCurrentSpeech();
    }

    /**
     * Listens to the default microphone for up to {@code timeoutSeconds} seconds
     * and returns the recognised text.
     *
     * Uses Windows System.Speech.Recognition.SpeechRecognitionEngine via a
     * temporary PowerShell script — no external JARs needed.
     *
     * This is a BLOCKING call — always run it on a background thread.
     *
     * @param timeoutSeconds Maximum seconds to wait for speech (1–10 recommended).
     * @return The recognised text string, or {@code null} if nothing was heard
     *         or the timeout expired.
     */
    public String listenOnce(int timeoutSeconds) {
        File tempScript = null;
        try {
            tempScript = File.createTempFile("chinni_stt_", ".ps1");

            // Write the STT PowerShell script to the temp file.
            // System.Speech.Recognition is built into Windows (no install needed).
            try (BufferedWriter w = new BufferedWriter(new FileWriter(tempScript))) {
                w.write("Add-Type -AssemblyName System.Speech");
                w.newLine();
                w.write("$r = New-Object System.Speech.Recognition.SpeechRecognitionEngine");
                w.newLine();
                // Use the default microphone
                w.write("$r.SetInputToDefaultAudioDevice()");
                w.newLine();
                // DictationGrammar accepts free-form speech (not limited to a fixed word list)
                w.write("$g = New-Object System.Speech.Recognition.DictationGrammar");
                w.newLine();
                w.write("$r.LoadGrammar($g)");
                w.newLine();
                // Recognise() blocks until speech detected or timeout
                w.write("$result = $r.Recognize([TimeSpan]::FromSeconds(" + Math.max(1, timeoutSeconds) + "))");
                w.newLine();
                // Output the recognised text (empty string if nothing heard)
                w.write("if ($result -ne $null) { Write-Output $result.Text } else { Write-Output '' }");
                w.newLine();
            }

            ProcessBuilder pb = new ProcessBuilder(
                "powershell.exe",
                "-NoProfile", "-NonInteractive",
                "-ExecutionPolicy", "Bypass",
                "-WindowStyle", "Hidden",
                "-File", tempScript.getAbsolutePath()
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();

            // Read the recognised text from stdout
            String recognised;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                recognised = reader.lines()
                                   .collect(Collectors.joining(" "))
                                   .trim();
            }
            process.waitFor();

            return recognised.isEmpty() ? null : recognised;

        } catch (IOException e) {
            System.err.println("[Chinni STT] Script error: " + e.getMessage());
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            if (tempScript != null && tempScript.exists()) {
                tempScript.delete();
            }
        }
    }

    /**
     * Shuts down the executor and kills any active TTS process.
     * Call this when the application exits to release resources.
     */
    public void shutdown() {
        stopCurrentSpeech();
        executor.shutdownNow();
    }

    // ----------------------------------------------------------------
    // Getters / Setters (Encapsulation)
    // ----------------------------------------------------------------

    /** @return Whether TTS is currently enabled. */
    public boolean isEnabled() { return enabled; }

    /**
     * Toggles TTS on or off at runtime.
     * If turning off mid-speech, stops the current speech immediately.
     *
     * @param enabled true = TTS on, false = muted.
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) stopCurrentSpeech();
    }

    /** @return Current speech rate (-10 to +10). */
    public int getRate() { return rate; }

    /**
     * Sets the speech rate.
     *
     * @param rate Value from -10 (very slow) to +10 (very fast).
     */
    public void setRate(int rate) {
        this.rate = Math.max(-10, Math.min(10, rate));
    }

    /** @return Current voice gender. */
    public Gender getGender() { return gender; }

    /**
     * Sets the TTS voice gender.
     * Changes take effect on the next call to {@link #speak(String)}.
     *
     * @param gender FEMALE, MALE, or NEUTRAL.
     */
    public void setGender(Gender gender) {
        this.gender = (gender != null) ? gender : Gender.FEMALE;
    }

    /** @return Current speech volume (0–100). */
    public int getVolume() { return volume; }

    /**
     * Sets the speech volume.
     *
     * @param volume Value from 0 (silent) to 100 (maximum).
     */
    public void setVolume(int volume) {
        this.volume = Math.max(0, Math.min(100, volume));
    }

    // ----------------------------------------------------------------
    // Private Implementation
    // ----------------------------------------------------------------

    /**
     * Cancels the current TTS future and forcibly kills the PowerShell
     * process to stop speech immediately.
     */
    private void stopCurrentSpeech() {
        if (currentTask != null && !currentTask.isDone()) {
            currentTask.cancel(true);
        }
        synchronized (processLock) {
            if (currentProcess != null && currentProcess.isAlive()) {
                currentProcess.destroyForcibly();
                currentProcess = null;
            }
        }
    }

    /**
     * Executes the actual TTS via a PowerShell subprocess.
     * Runs on the background executor thread.
     *
     * The PowerShell command:
     *  1. Loads System.Speech assembly (built into Windows).
     *  2. Creates a SpeechSynthesizer instance.
     *  3. Sets rate and volume from our fields.
     *  4. Calls Speak() with the cleaned text.
     *
     * @param text The sanitised text to speak.
     */
    private void runTTS(String text) {
        // Escape single quotes in the text to prevent PowerShell string injection
        String escaped = text.replace("'", "''");

        // ----------------------------------------------------------------
        // Write the TTS script to a temporary .ps1 file.
        //
        // WHY a file instead of -Command inline string?
        //   When Java passes a complex PowerShell command as a single
        //   -Command argument, the shell re-parses it and mangles:
        //     - $variable names (stripped or misread)
        //     - { } block syntax (broken)
        //     - :: operator in type casts (tokenisation error)
        //   Writing to a .ps1 file and using -File avoids ALL of this.
        // ----------------------------------------------------------------
        File tempScript = null;
        try {
            // Create a unique temp file in the system's temp directory
            tempScript = File.createTempFile("chinni_tts_", ".ps1");

            // Write the PowerShell script — each line is written literally,
            // so $synth, ::Female, try/catch etc. are preserved exactly.
            try (BufferedWriter w = new BufferedWriter(new FileWriter(tempScript))) {
                w.write("Add-Type -AssemblyName System.Speech");
                w.newLine();
                w.write("$synth = New-Object System.Speech.Synthesis.SpeechSynthesizer");
                w.newLine();
                // Try to select the requested gender voice; fall back silently if not installed
                w.write("try {");
                w.newLine();
                w.write("  $synth.SelectVoiceByHints([System.Speech.Synthesis.VoiceGender]::" + gender.psName + ")");
                w.newLine();
                w.write("} catch {}");
                w.newLine();
                w.write("$synth.Rate = " + rate);
                w.newLine();
                w.write("$synth.Volume = " + volume);
                w.newLine();
                w.write("$synth.Speak('" + escaped + "')");
                w.newLine();
            }

            // Execute the script file — -File is reliable for multi-line PS scripts
            ProcessBuilder pb = new ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-NonInteractive",
                "-ExecutionPolicy", "Bypass",
                "-WindowStyle", "Hidden",
                "-File", tempScript.getAbsolutePath()
            );
            pb.redirectErrorStream(true);

            Process process = pb.start();

            // Register the process so it can be killed by stop()
            synchronized (processLock) {
                currentProcess = process;
            }

            // Wait for speech to complete (blocks only this background thread)
            process.waitFor();

        } catch (IOException e) {
            System.err.println("[Chinni TTS] Script write/execute error: " + e.getMessage());
        } catch (InterruptedException e) {
            // Task was cancelled — kill the running process
            synchronized (processLock) {
                if (currentProcess != null) currentProcess.destroyForcibly();
            }
            Thread.currentThread().interrupt();
        } finally {
            synchronized (processLock) {
                currentProcess = null;
            }
            // Always delete the temp script file
            if (tempScript != null && tempScript.exists()) {
                tempScript.delete();
            }
        }
    }

    /**
     * Cleans raw chatbot response text so it is speakable:
     *  1. Strips ANSI colour codes.
     *  2. Strips emoji / non-ASCII symbols.
     *  3. Strips Unicode box-drawing characters used in menus.
     *  4. Replaces bullet points with a verbal pause cue.
     *  5. Collapses multiple blank lines.
     *  6. Trims the result.
     *
     * @param raw The raw text from the chatbot response.
     * @return A clean, speakable string.
     */
    private String sanitise(String raw) {
        String s = raw;
        s = ANSI_PATTERN.matcher(s).replaceAll("");   // strip ANSI
        s = EMOJI_PATTERN.matcher(s).replaceAll("");  // strip emoji
        s = BOX_PATTERN.matcher(s).replaceAll(" ");   // strip box chars
        s = s.replace("•", ",");                      // bullets → pause
        s = s.replace("—", ",");                      // em-dash → pause
        s = s.replace("|", ",");                      // pipes → pause
        s = s.replaceAll("\\s{3,}", "  ");            // collapse whitespace
        s = s.replaceAll("(?m)^\\s*$\\n?", "");       // remove blank lines
        return s.trim();
    }
}
