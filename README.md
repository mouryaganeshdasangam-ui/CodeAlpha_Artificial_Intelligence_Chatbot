# 🤖 Chinni — AI Chatbot  
### Code Alpha Internship Project | Java OOP + Hybrid NLP (ML + Rule-Based)

---

## 📋 Table of Contents

1. [Project Overview](#-project-overview)  
2. [Class Architecture & OOP Concepts](#-class-architecture--oop-concepts)  
3. [NLP & Machine Learning Techniques](#-nlp--machine-learning-techniques)  
4. [Features](#-features)  
5. [Project Structure](#-project-structure)  
6. [Execution Steps](#-execution-steps)  
7. [Sample Input & Output](#-sample-input--output)  
8. [OOP Concepts Explained](#-oop-concepts-explained)  
9. [Project Workflow Diagram](#-project-workflow-diagram)  
10. [Advanced Features](#-advanced-features)  
11. [Testing Guide](#-testing-guide)  

---

## 🎯 Project Overview

**Chinni** is an advanced, Java-based AI Chatbot that simulates intelligent conversation using a **Hybrid NLP Engine (Machine Learning + Rule-Based Fallbacks)**. It was developed as part of the **Code Alpha Java Internship** to demonstrate:

- Advanced Object-Oriented Programming (OOP) with modular architecture  
- Machine Learning NLP: TF-IDF vectorisation, Naive Bayes Classification, and Text Preprocessing (Stemming & Stop-words)  
- Data Science & Analytics: Real-time confidence tracking, performance metrics, and CSV reporting  
- Dual interface: **Console mode** and **Java Swing GUI mode**  
- File I/O for persistent chat history and analytics data  
- Clean, well-commented, production-quality Java code  

---

## 🏗️ Class Architecture & OOP Concepts

The project is divided into **4 primary classes**, each with a single, well-defined responsibility:

| Class | Role | OOP Principle |
|---|---|---|
| `MLEngine` & `NaiveBayesClassifier` | Machine Learning Core — trains intents using TF-IDF and Naive Bayes probabilities | Abstraction, Encapsulation |
| `TextPreprocessor` | NLP Utility — handles tokenisation, stop-word removal, and suffix stemming | Single Responsibility |
| `AnalyticsEngine` | Data Science — tracks prediction confidence, calculates statistics, and exports CSVs | Singleton Pattern |
| `ResponseManager` | Orchestrator — combines ML predictions with rule-based fallback and sentiment analysis | Encapsulation, Delegation |
| `Chatbot` | Session entity — maintains state, history, message processing | Encapsulation, Composition (HAS-A) |
| `UserInterface` & `ChatbotGUI` | I/O — Console/GUI interfaces with coloured output, file I/O, and voice simulation | Inheritance, Event-Driven |
| `Main` | Application entry — wires all classes, runs the loop | Composition |

---

## 🧠 NLP & Machine Learning Techniques

### 1. Text Preprocessing Pipeline
Raw user input is passed through `TextPreprocessor`, applying critical NLP techniques:
- **Tokenisation & Cleaning:** Removes punctuation and splits sentences into words.
- **Stop-Word Removal:** Filters out low-value words (e.g., "the", "is", "at") to reduce noise.
- **Stemming:** Strips common English suffixes (e.g., "running" → "run", "cats" → "cat") to unify word forms.

### 2. TF-IDF Vectorisation
The `MLEngine` converts words into mathematical vectors using **Term Frequency - Inverse Document Frequency (TF-IDF)**. This highlights words that are unique to specific intents while down-weighting globally common terms, allowing the algorithm to focus on the semantic meaning of the sentence.

### 3. Naive Bayes Classification
A custom `NaiveBayesClassifier` computes the statistical probability of the user's intent based on prior training data. It uses **Laplace Smoothing** to handle unseen vocabulary and calculates a confidence percentage for its prediction. If the confidence exceeds 35%, the ML response is used.

### 4. Rule-Based Fallback & Sentiment Detection
If the ML engine yields low confidence, the `ResponseManager` falls back to a robust rule-based system:
- **Sentiment Lexicon:** Detects emotional states (happy, sad, angry, excited) using targeted keywords.
- **Regex & Substring Matching:** Scans for hardcoded topics to ensure the bot always has a relevant answer.

### 5. Analytics & Frequency Tracking
The system tracks the most discussed topics using a `HashMap` frequency counter, and the `AnalyticsEngine` logs prediction statistics (mean confidence, standard deviation, ML vs. Rule-Based ratio) for data science reporting.

---

## ✨ Features

### Core Features
| Feature | Implementation |
|---|---|
| Continuous chat loop | `while (chatbot.isRunning())` in Main |
| Greeting responses | Keyword match: hello, hi, hey, good morning… |
| FAQ: Name, Time, Date | `LocalTime.now()`, `LocalDate.now()` |
| Weather simulation | Randomised simulated weather reports |
| Java programming info | Keyword: java, oop, jvm, inheritance… |
| Internship info | Keyword: internship, code alpha, apply… |
| Help command | `help` → formatted menu |
| Exit command | `exit`/`bye` → graceful shutdown |
| Empty input handling | Warning + re-prompt without crashing |
| Timestamp display | Every message shows `hh:mm:ss a` |
| Personalised greeting | Uses user's name throughout session |

### Advanced Features
| Feature | Implementation |
|---|---|
| Sentiment Detection | 4-class lexicon: happy, sad, angry, excited |
| File I/O — Save History | `BufferedWriter` → `chat_history/<Name>.txt` |
| Load Previous History | `BufferedReader` → reads existing file on startup |
| Keyword Frequency (ML-like) | `HashMap<String, Integer>` + `merge()` |
| Java Swing GUI | Full dark-theme GUI with styled chat panes |
| Voice I/O Simulation | 🎙️ mic icon (input) + 🔊 speaker icon (output) |
| Session Summary | Message count, top topic, duration |

---

## 📁 Project Structure

```
Artificial Intelligence Chatbot/
│
├── Main.java              ← Entry point; mode selection; console loop
├── Chatbot.java           ← Core chatbot entity; session state; history
├── ResponseManager.java   ← NLP engine; keyword matching; responses
├── UserInterface.java     ← Console I/O; File I/O; voice simulation
├── ChatbotGUI.java        ← Java Swing GUI version
│
├── chat_history/          ← Auto-created; stores history_<Name>.txt files
│   └── history_Alex.txt   ← Example saved session
│
└── README.md              ← This documentation file
```

---

## ▶️ Execution Steps

### Prerequisites
- **Java 17+** (or Java 11+)  
- A terminal (Command Prompt, PowerShell, or Windows Terminal for colour support)

### Step 1 — Navigate to the project folder
```bash
cd "Artificial Intelligence Chatbot"
```

### Step 2 — Compile all Java files
```bash
javac *.java
```

### Step 3 — Run the application
```bash
java Main
```

### Step 4 — Choose your mode
```
Choose your experience:
  [1] Console Mode  (text-based terminal)
  [2] GUI Mode      (Java Swing window)

Enter 1 or 2:
```

> 💡 **Tip**: Use **Windows Terminal** for full ANSI colour support in Console Mode.

---

## 💬 Sample Input & Output

### Console Mode

```
  ╔══════════════════════════════════════════════════════╗
  ║           CHINNI — AI CHATBOT  v1.0                 ║
  ║       Powered by Java & Hybrid NLP (ML + Rules)      ║
  ║            Code Alpha Internship Project            ║
  ╚══════════════════════════════════════════════════════╝

  👤 Please enter your name to get started:
  > Alex

  🤖 Chinni  [10:30:00 AM]
     Hello, Alex! 👋 I'm Chinni (v1.0), your AI-powered assistant.
     Session started at 10:30:00 AM.
     Type 'help' to see what I can do, or just start chatting!
     🔊 [Voice output simulated]
  ────────────────────────────────────────────────────────

  You » hello

  🤖 Chinni  [10:30:05 AM]
     Hi there! 😊 I'm Chinni, your AI assistant. What can I do for you?
     🔊 [Voice output simulated]

  You » what time is it

  🤖 Chinni  [10:30:12 AM]
     🕐 The current time is: 10:30:12 AM

  You » i am sad

  🤖 Chinni  [10:30:20 AM]
     I understand. It's okay to feel that way sometimes. I'm here for you. 💙

  You » tell me about java

  🤖 Chinni  [10:30:28 AM]
     ☕ Java is a powerful, object-oriented programming language!
        Key features:
        • Platform Independence (Write Once, Run Anywhere)
        • Strong OOP support (Classes, Inheritance, Polymorphism)
        ...

  You » bye

  🤖 Chinni  [10:30:35 AM]
     Goodbye! 👋 It was a pleasure chatting with you!

  📊 Session Summary for Alex:
     ├─ Messages Exchanged : 5
     ├─ Top Topic Asked    : java
     ├─ Session Duration   : 0 min 35 sec
     └─ Session Started    : 10:30:00 AM

  💾 Chat history saved to: chat_history/history_Alex.txt
```

---

## 🧩 OOP Concepts Explained

### 1. Classes and Objects
Each `.java` file defines a **class** — a blueprint for objects:
```java
Chatbot chatbot = new Chatbot("Alex");  // Object creation
```

### 2. Encapsulation
All fields in every class are `private`. Data is accessed only through public getter/setter methods:
```java
private String userName;                // Private field
public String getUserName() { return userName; }  // Public getter
```

### 3. Constructors
Each class has a constructor that initialises its state:
```java
public Chatbot(String userName) {
    this.userName = userName;
    this.conversationHistory = new ArrayList<>();
    this.responseManager = new ResponseManager();
}
```

### 4. Inheritance
`ChatbotGUI` extends `JFrame` — it **IS-A** JFrame with additional chatbot capabilities:
```java
public class ChatbotGUI extends JFrame { ... }
```

### 5. Composition (HAS-A)
`Chatbot` contains a `ResponseManager` — it **HAS-A** response engine:
```java
private final ResponseManager responseManager;  // Composition
```

### 6. Abstraction
`ResponseManager` exposes `getResponse(String input)` — callers don't need to know how NLP works internally.

### 7. Polymorphism
`ResponseManager.getResponse()` is designed so subclasses could override it to implement different NLP strategies.

---

## 🗺️ Project Workflow Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                          Main.java                          │
│  1. Create UserInterface                                    │
│  2. Print banner → Prompt name → Choose mode                │
└───────────────────────┬─────────────────────────────────────┘
                        │
          ┌─────────────┴─────────────┐
          │                           │
          ▼                           ▼
  [Console Mode]              [GUI Mode]
  runConsoleMode()            ChatbotGUI(userName)
          │                           │
          ▼                           ▼
  Create Chatbot              Create Chatbot
  Load History                Build Swing Window
          │                           │
          ▼                           ▼
  ┌─── Chat Loop ───┐         ┌─── Event Loop ───┐
  │ printPrompt()   │         │ User types input  │
  │ readInput()     │         │ sendButton click  │
  │ printUserMsg()  │         │ handleSend()      │
  │                 │         └──────────────────┘
  └────────┬────────┘
           │
           ▼
  Chatbot.processMessage()
           │
     ┌─────┴──────┐
     │ Validate   │ empty? → warning
     │ Exit?      │ bye/exit → end session
     │            │
     ▼            ▼
  ResponseManager.getResponse()
           │
    Hybrid NLP Pipeline:
    1. TextPreprocessor (Tokenise/Stop-words/Stem)
    2. MLEngine.classify() (TF-IDF + Naive Bayes)
       ├─ High Confidence (>35%) → ML Response
       └─ Low Confidence → Rule-Based Fallback
    3. detectSentiment()  → emotional response
    4. matchKeywords()    → topic response
    5. trackKeyword() & AnalyticsEngine logging
           │
           ▼
  Return response string
           │
           ▼
  UserInterface.printBotMessage()
  + Voice simulation cue 🔊
           │
           ▼
  Session ends → saveHistoryToFile()
  (BufferedWriter → chat_history/*.txt)
```

---

## 🚀 Advanced Features

### Data Science & Analytics Engine
A dedicated `AnalyticsEngine` passively records metadata for every interaction, including confidence scores and classification methods. When the session ends, it prints a comprehensive statistical report (mean, standard deviation, and ML vs Rule-Based ratios) and automatically exports the dataset to a timestamped CSV file (`analytics_<Name>_<Date>.csv`).

### Machine Learning Extensibility
The `MLEngine` can be dynamically trained at runtime using the `learn(phrase, intent)` method, allowing the chatbot to expand its vocabulary and improve its probability models without requiring hardcoded rule updates.

### Sentiment Detection
The chatbot identifies emotional state before keyword matching using a 4-class sentiment lexicon:
- **Happy** → supportive, celebratory response
- **Sad** → empathetic, comforting response
- **Angry** → de-escalating, calm response
- **Excited** → enthusiastic, energetic response

### File I/O — Persistent History
On exit, the complete `ArrayList<String>` conversation log is written to:
```
chat_history/history_<UserName>.txt
```
On next launch, the user is offered the option to reload and view previous sessions.

### Java Swing GUI
Full dark-themed GUI with:
- Scrollable `JTextPane` with styled message bubbles  
- ANSI-like colour via `StyledDocument` and named styles  
- Save history button and auto-save on window close  
- Emoji support via system fonts  

### Voice Simulation
Every interaction shows visual voice cues:
- 🎙️ before user input (microphone / speech-to-text simulation)  
- 🔊 after bot output (speaker / text-to-speech simulation)  

---

## 🧪 Testing Guide

### Functional Test Cases

| Test Input | Expected Category | Expected Behaviour |
|---|---|---|
| `hello` | Greeting | Random greeting response |
| `good morning` | Greeting | Random greeting response |
| `what time is it` | Time | Current system time |
| `today's date` | Date | Current system date |
| `how's the weather` | Weather | Simulated weather report |
| `tell me about java` | Java | OOP/Java explanation |
| `internship info` | Internship | Code Alpha details |
| `what is AI` | AI/ML | AI explanation |
| `i am happy` | Sentiment | Happy response |
| `i am sad` | Sentiment | Empathetic response |
| `i am angry` | Sentiment | De-escalating response |
| `tell me a joke` | Joke | Programming joke |
| `inspire me` | Motivation | Motivational quote |
| `help` | Help | Full command menu |
| `bye` | Exit | Farewell + summary + save |
| *(empty Enter)* | Validation | Warning message |
| `xyz123qwerty` | Unknown | Default fallback response |

### Boundary Tests
- Press **Enter** on an empty line → should display warning, not crash  
- Type `exit`, `quit`, `bye`, `goodbye` → all should end the session  
- Run twice with the same username → second run should offer to load history  

---

## 👤 Author

**Code Alpha Internship — Artificial Intelligence Task**  
Built with ❤️ using Java | OOP | Rule-Based NLP | Java Swing  
Version: Chinni v1.0 | June 2026
