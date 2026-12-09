package org.example;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * THE PHONE - a branching text game.
 *
 * Data structures used:
 *   HashMap  - the scene graph (id -> Scene) and the question pool (topic -> questions)
 *   Stack    - Deque<String> of visited scene ids, used for "back" and the Stacks easter egg
 *   HashSet  - scenes already visited and questions already asked
 *   Queue    - LinkedBlockingQueue of console input lines, so the timed quiz can count down
 *
 * Sorting algorithm:
 *   Merge sort (hand written in QuestionPool) sorts questions easy -> hard before asking.
 */
public class Main {

    private static final int TIME_LIMIT_SECONDS = 30;
    private static final String LETTERS = "ABCD";
    private static final InputLine END_OF_INPUT = new InputLine("", 0);

    /** A scene of the story. Empty choices means the story stops here. */
    record Scene(String text, List<String> choices, List<String> next) {
        static Scene of(String text, String... choicesAndTargets) {
            List<String> choices = new ArrayList<>();
            List<String> next = new ArrayList<>();
            for (int i = 0; i < choicesAndTargets.length; i += 2) {
                choices.add(choicesAndTargets[i]);
                next.add(choicesAndTargets[i + 1]);
            }
            return new Scene(text, choices, next);
        }

        static Scene ending(String text) {
            return new Scene(text, new ArrayList<>(), new ArrayList<>());
        }
    }

    private record InputLine(String text, long receivedAt) {}

    // HashMap: the whole scene graph
    private static final Map<String, Scene> STORY = new HashMap<>();
    // Stack: where the player has been (newest on top)
    private static final Deque<String> HISTORY = new ArrayDeque<>();
    // HashSet: which scenes have been seen at least once
    private static final Set<String> VISITED = new HashSet<>();

    private static final QuestionPool POOL = new QuestionPool();
    private static final Random RANDOM = new Random();

    private static BlockingQueue<InputLine> input;
    private static String playerName = "stranger";
    private static int score;

    public static void main(String[] args) throws InterruptedException {
        buildStory();
        input = startInputReader();

        System.out.println("=== THE PHONE ===");
        System.out.println("Type the number of your choice. Type BACK to undo, STACKS to see your path, QUIT to stop.");

        String sceneId = "START";
        while (sceneId != null) {
            // special scenes are run by code instead of being plain text
            switch (sceneId) {
                case "QUIZ" -> {
                    sceneId = runTimedChallenge();
                    continue;
                }
                case "FIVE_QUESTIONS" -> {
                    sceneId = runFiveQuestions(false);
                    continue;
                }
                case "ASK_NAME" -> {
                    sceneId = askName();
                    continue;
                }
                case "ACT2" -> {
                    sceneId = runAct2();
                    continue;
                }
                case "GUESS10" -> {
                    sceneId = guessNumber(10, "1.DEREE", "1.DAKAH_OPENS");
                    continue;
                }
                case "GUESS5" -> {
                    sceneId = guessNumber(5, "GUESS_WIN", "GUESS_LOSE");
                    continue;
                }
                default -> { }
            }

            Scene scene = STORY.get(sceneId);
            if (scene == null) {
                System.out.println("\n[This branch of the script has not been written yet.]");
                break;
            }

            HISTORY.push(sceneId);   // stack push
            VISITED.add(sceneId);    // hash set

            System.out.println();
            System.out.println(scene.text());

            if (scene.choices().isEmpty()) {
                break;
            }
            sceneId = choose(scene);
        }

        System.out.println();
        System.out.println("--- THE END ---");
        System.out.println("Scenes visited: " + VISITED.size()
                + " | Questions asked: " + POOL.askedCount());
        printPath();
    }

    // ------------------------------------------------------------------ story

    private static void buildStory() {
        STORY.put("START", Scene.of("""
                You know it can't be your car stereo. For one thing, you hate that song.

                A few minutes later it starts again - loud, grating, and definitely coming
                from inside your car. Then it hits you. Her phone. The girl you just had
                dinner with must have left it behind.

                You're almost halfway home, and seeing her again is the last thing you want
                to do. Your window happens to be open, and the phone could somehow find its
                way out. Out of your car. Out of your life.""",
                "Make a U-turn and return the phone now.", "ACT1",
                "Put it off until later.", "ACT2",
                "Throw it out.", "ACT3"));

        // ---------------- Act 1 ----------------
        STORY.put("ACT1", Scene.of("""
                ACT 1 - RETURN THE PHONE

                "Two seconds," you tell yourself. "Knock on the door. Hand the phone to
                whoever answers. Leave." Simple. Then you remember the roommates.

                There's one way to avoid Dakah: answer one of her challenge questions.
                She's big on coding, data structures, algorithms, and math.""",
                "Take the challenge and avoid Dakah.", "QUIZ",
                "Take your chances. You'll only have to deal with her for a second.", "1.B"));

        STORY.put("1.DEREE", Scene.of("""
                A message appears: "Next time, it won't be this easy."

                You knock. Deree, the other roommate, opens the door.""",
                "Go inside.", "1.E"));

        STORY.put("1.DAKAH", Scene.of("""
                You knock. Guess who opens the door? Dakah.

                "Well, look who decided to take his chances."

                You get one chance to erase Dakah's memory of your attempt to avoid her.
                She is thinking of a number from one to ten.""",
                "Guess a number.", "GUESS10"));

        STORY.put("1.B", Scene.of("""
                You knock. Dakah opens the door. Her eyes stay on you, so apparently you're
                going to have to use words.

                "This is Linah's. She left it in my car."

                "That's sweet of you." Deree comes to the door. "Linah's not here, though.
                Isn't she supposed to be with you?\"""",
                "Explain what happened.", "1.C",
                "Say you're in a hurry and try to hand over the phone.", "1.D"));

        STORY.put("1.C", Scene.of("""
                You tell them about the date, the drive back, and the phone that started
                ringing halfway home. The roommates exchange a look, then step aside.

                "Come in," Deree says. "We'd love to hear the rest."

                They seem a little too interested.""",
                "Go inside.", "1.E"));

        STORY.put("1.D", Scene.of("""
                "We're in a hurry too," Dakah says. "We'd like to know where our friend is.
                The one who left with you two hours ago and hasn't come home. You can explain
                it to the doorman."

                "I don't think that'll be necessary," the other roommate says. "I'm Deree.
                Why don't you come in? We'll figure out where Linah is together.\"""",
                "Enter the apartment.", "1.E",
                "Deal with the doorman.", "1.F"));

        STORY.put("1.F", Scene.ending("""
                The doorman is not much of a listener, and he's in no mood to trust a stranger
                holding a missing woman's phone. Before long you're on your way to the police
                station for further questioning.

                YOU LOSE."""));

        STORY.put("1.E", Scene.of("""
                Deree leads you into the living room. "Please, sit down."

                She points to the most unwelcoming chair you've ever seen. You'd feel much
                better about sitting down if it didn't look quite so much like an electric
                chair.""",
                "Sit in the chair.", "1.X",
                "Pretend you didn't notice and choose another seat.", "1.Y",
                "Stand behind the chair and hope a better option appears.", "1.Z",
                "Be honest about how you feel about the chair.", "1.O"));

        STORY.put("1.X", Scene.of("""
                You sit. Dakah smiles, and you immediately realize your mistake.

                "Maybe you and I will get along just fine," she says. "Assuming you're an
                honest man."

                She takes a strange-looking remote from the top shelf of the bookcase and
                points it at you.

                "WHERE IS LINAH?\"""",
                "Tell her everything. Every detail. Every thought.", "1.X.A",
                "\"I honestly don't know. Do you think I'd come back here if I'd done something to her?\"", "1.X.B",
                "\"I'm sorry you're worried, but I really have to go.\"", "1.X.C",
                "Try to knock the remote out of her hand.", "1.X.E"));

        STORY.put("1.X.A", Scene.of("""
                You tell them about dinner, about when the conversation stopped, about the
                silent drive and the ringing phone. By the time you finish, you've shared more
                than you intended.

                "Oh," Dakah says, and lowers the remote. "Sorry about your date."

                "No, wait," Deree says. "Maybe it's fate. You're worried about Linah too,
                right? Why don't you stay and give her the phone yourself?\"""",
                "Stay. Maybe this is another chance with Linah.", "ASK_NAME",
                "Leave. Her friends almost electrocuted you.", "A2",
                "Accept the peaceful exit and go home.", "A3"));

        STORY.put("1.X.B", Scene.of("""
                "I honestly don't know. Do you think I'd come back here if I'd done something
                to her?"

                Dakah's thumb stays on the remote. "That's exactly what someone would say."

                Deree sighs. "Dakah. Let him talk.\"""",
                "Stand by your story.", "1.X.A",
                "Say you've already told the truth and leave it there.", "1.X.C"));

        STORY.put("1.X.C", Scene.ending("""
                "I'm sorry you're worried about your friend, but I really have to go."

                Dakah presses a button. Nothing happens - the batteries are dead. She looks
                genuinely disappointed.

                You leave the phone on the table and walk out. No second date, but no police
                station either.

                YOU SURVIVE. Nobody wins."""));

        STORY.put("1.X.E", Scene.ending("""
                You lunge for the remote. It turns out the chair was plugged in after all.

                YOU LOSE."""));

        STORY.put("1.Y", Scene.of("""
                You slide into the armchair by the window as if that were always the plan.

                "He noticed," Deree whispers.
                "Of course he noticed," Dakah says. "Nobody is that casual."

                Dakah sits down across from you with a sheet of paper.""",
                "Let her ask her questions.", "ASK_NAME",
                "Make an excuse and go home.", "A3"));

        STORY.put("1.Z", Scene.of("""
                You stand behind the chair, one hand on its back, waiting for a better option
                to present itself. None does. Standing there starts to look stranger than
                sitting ever would have.""",
                "Give up and sit in the chair.", "1.X",
                "Keep standing and say nothing.", "1.Z.KEEP"));

        STORY.put("1.Z.KEEP", Scene.ending("""
                You keep standing. The silence stretches until Deree finally opens the door
                for you.

                "Thanks for the phone," she says.

                YOU LOSE - politely."""));

        STORY.put("1.O", Scene.of("""
                "I'm sorry - is that chair safe? It looks like something out of a prison
                movie."

                Dakah laughs for the first time all night. "It's a prop. Deree builds sets."

                "It is NOT a prop," Deree says.""",
                "Sit in the strange chair anyway.", "1.X",
                "Choose a comfortable chair.", "1.Y"));

        STORY.put("A2", Scene.of("""
                Dakah ends a call and tosses her phone onto the couch. "That was Kal. Linah's
                with her."

                Good. Mystery solved. Time to -

                "So," Dakah says, turning toward you, "it's not enough that you think Linah's
                a psycho. You think we're psychos too?"

                You are almost certain you didn't say that out loud.""",
                "Apologize.", "A2.1",
                "Take Dakah's challenge to erase what just happened.", "QUIZ"));

        STORY.put("A2.1", Scene.ending("""
                "I'm sorry."

                "Apology accepted," Dakah says. "Trusting you again might take a little
                longer. I'm out, Deree. He's all yours."

                Deree walks you to the door. "She's sweet once you get to know her."

                You go home with your dignity and nothing else."""));

        STORY.put("A3", Scene.ending("""
                You hand over the phone, thank them, and leave while the leaving is good.

                No second date. No electric chair. Call it a draw."""));

        // ---------------- Act 3 ----------------
        STORY.put("ACT3", Scene.of("""
                ACT 3 - THROW THE PHONE OUT

                The phone is gone. You'll never have to see the girl again. "Good ridd-"

                Thud. Something slams into the back of your car. A large truck is right behind
                you, and the driver isn't trying to get your attention. He's trying to push you
                off the road.

                You speed up. A few seconds later he's pulled up beside you, leaning on the
                horn and waving you toward the curb.""",
                "Pull over.", "3.1",
                "Keep speeding up.", "3.SPEED"));

        STORY.put("3.SPEED", Scene.ending("""
                You floor it. The truck falls back, then takes the corner you were about to
                take.

                You never find out what he wanted. You also never get your deposit back on the
                bumper.

                YOU ESCAPE. Barely."""));

        STORY.put("3.1", Scene.of("""
                The truck swerves in front of you and stops at an angle. The driver jumps out
                with a baseball bat and storms toward your window.

                He looked much bigger in the truck. You wonder how such a small body can
                contain that much anger.

                "OPEN UP! GET OUT!\"""",
                "Back up and try to get away.", "3.1.A",
                "Get out and deal with him. At least you're bigger.", "3.1.B"));

        STORY.put("3.1.A", Scene.ending("""
                You throw it in reverse. He jumps back into the truck.

                Two blocks later he's behind you again, and this time he doesn't bother with
                the horn.

                YOU LOSE."""));

        STORY.put("3.1.B", Scene.of("""
                You get out and stop a couple of feet away from him. He keeps tapping the bat
                against his open palm.

                "I'm going to ask you a simple question," he says, his voice much deeper than
                you expected. "And I want a straight answer."

                "WHERE IS MY DAUGHTER?\"""",
                "\"Excuse me. What?\"", "3.1.B.1",
                "\"I dropped her off at her apartment thirty minutes ago.\"", "3.1.B.3",
                "\"If you mean Linah, sir, I just dropped her off at her apartment.\"", "3.1.B.4"));

        STORY.put("3.1.B.1", Scene.ending("""
                He swings the bat into your window. Glass shatters.

                Whatever you say next, you say it to a police officer about your own car.

                YOU LOSE."""));

        STORY.put("3.1.B.3", Scene.of("""
                "I dropped her off at her apartment thirty minutes ago."

                "Thirty minutes." He lowers the bat an inch. "Then why is her phone off?\"""",
                "Explain everything, including the phone.", "3.1.B.3.B1",
                "Say nothing about the phone.", "3.1.B.3.B2"));

        STORY.put("3.1.B.3.B1", Scene.ending("""
                You tell him the whole thing - the dinner, the silence, the phone, the open
                window.

                He stares at you for a long moment, then puts the bat in the truck.

                "You're an idiot," he says. "But you're an honest idiot. Get in. We're buying
                my daughter a new phone."

                YOU WIN - sort of."""));

        STORY.put("3.1.B.3.B2", Scene.ending("""
                You leave the phone out of it. He checks the road behind you and finds it in
                the gutter, screen up, still ringing.

                YOU LOSE."""));

        STORY.put("3.1.B.4", Scene.of("""
                "If you mean Linah, sir, I just dropped her off at her apartment."

                Using her name changes his face. "You know her name."

                "We had dinner.\"""",
                "Apologize and confess everything.", "3.1.B.4.C1",
                "\"I don't know\" anything about the phone.", "3.1.B.4.C2"));

        STORY.put("3.1.B.4.C1", Scene.ending("""
                You confess all of it, including the window.

                He doesn't forgive you. He does drive you home, and he does tell Linah you
                told the truth.

                YOU WIN a second chance you probably don't deserve."""));

        STORY.put("3.1.B.4.C2", Scene.ending("""
                "I don't know."

                "Try again," he says, and taps the bat once against your tire.

                You run out of answers before he runs out of patience.

                YOU LOSE."""));
    }

    // ------------------------------------------------------------- navigation

    /** Prints a scene's choices and returns the id of the chosen next scene. */
    private static String choose(Scene scene) throws InterruptedException {
        for (int i = 0; i < scene.choices().size(); i++) {
            System.out.println("  " + (i + 1) + ". " + scene.choices().get(i));
        }
        while (true) {
            System.out.print("Your choice (1-" + scene.choices().size() + "): ");
            System.out.flush();

            InputLine line = input.take();
            if (line == END_OF_INPUT) {
                return null;
            }
            String text = line.text();

            String command = handleCommand(text);
            if ("QUIT".equals(command)) {
                return null;
            }
            if ("BACK".equals(command)) {
                return goBack();
            }
            if ("HANDLED".equals(command)) {
                continue;
            }

            try {
                int choice = Integer.parseInt(text);
                if (choice >= 1 && choice <= scene.choices().size()) {
                    return scene.next().get(choice - 1);
                }
            } catch (NumberFormatException ignored) {
                // fall through to the hint below
            }
            System.out.println("Please enter a number from 1 to " + scene.choices().size() + ".");
        }
    }

    /** Returns QUIT, BACK, HANDLED, or null if the text was not a command. */
    private static String handleCommand(String text) {
        String upper = text.toUpperCase(Locale.ROOT);
        switch (upper) {
            case "QUIT" -> {
                return "QUIT";
            }
            case "BACK" -> {
                return "BACK";
            }
            case "STACKS", "STACK" -> {
                printPath();
                return "HANDLED";
            }
            default -> {
                return null;
            }
        }
    }

    /**
     * Stack pop: drop the current scene and the one before it, then replay that
     * earlier scene. This is the undo the script's "return to ..." nodes need.
     */
    private static String goBack() {
        if (!HISTORY.isEmpty()) {
            HISTORY.pop(); // the scene we are standing in
        }
        if (HISTORY.isEmpty()) {
            System.out.println("You're at the beginning of the story.");
            return "START";
        }
        return HISTORY.pop();
    }

    /** The Stacks easter egg: shows the scene-history stack, newest first. */
    private static void printPath() {
        System.out.println("Your path (top of stack first): " + String.join(" <- ", HISTORY));
    }

    // ------------------------------------------------------------- challenges

    /** Dakah's timed quicksort question. Thirty seconds, one attempt. */
    private static String runTimedChallenge() throws InterruptedException {
        Question question = POOL.find("Algorithms", "What is the worst-case time complexity of quicksort");
        System.out.println();
        System.out.println("\"You want to avoid me, huh? Fine. " + question.getText()
                + " You have thirty seconds.\"");
        System.out.println("(Having second thoughts? Type Stacks.)");
        for (int i = 0; i < question.getOptions().length; i++) {
            System.out.println("  " + LETTERS.charAt(i) + ") " + question.getOptions()[i]);
        }

        long oneSecond = TimeUnit.SECONDS.toNanos(1);
        long deadline = System.nanoTime() + TIME_LIMIT_SECONDS * oneSecond;

        while (true) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                break;
            }
            long secondsLeft = (remaining + oneSecond - 1) / oneSecond;
            System.out.print("\rTime left: " + secondsLeft + "s | Enter A, B, C, or D: ");
            System.out.flush();

            InputLine answer = input.poll(remaining - (secondsLeft - 1) * oneSecond,
                    TimeUnit.NANOSECONDS);
            if (answer == END_OF_INPUT) {
                return null;
            }
            if (answer == null) {
                continue;
            }
            if (answer.receivedAt() > deadline) {
                break;
            }

            String text = answer.text().toUpperCase(Locale.ROOT);
            if ("STACKS".equals(text)) {
                System.out.println();
                printPath();
                continue;
            }
            if (text.length() == 1 && LETTERS.indexOf(text) >= 0) {
                System.out.println();
                if (text.charAt(0) == question.getAnswer()) {
                    return "1.DEREE";
                }
                System.out.println("Wrong.");
                return "1.DAKAH";
            }
            System.out.println("\nPlease enter A, B, C, or D. The timer is still running.");
        }

        System.out.println("\nTime's up!");
        return "1.DAKAH";
    }

    private static String askName() throws InterruptedException {
        System.out.println();
        System.out.println("""
                "You're staying!" Deree beams. "I'll get some refreshments."

                "What's your name?" Dakah asks.""");
        System.out.print("Enter your name: ");
        System.out.flush();

        InputLine line = input.take();
        if (line == END_OF_INPUT) {
            return null;
        }
        if (!line.text().isBlank()) {
            playerName = line.text();
        }

        System.out.println("\n\"Nice to meet you, " + playerName + ".\"");
        System.out.println("""

                She picks up a sheet of paper. "First things first. I don't want you to feel
                pressured, but we have a few questions we'd like to ask."

                The remote is still within reach. You feel a little pressured.""");

        Scene questionGate = Scene.of("",
                "\"Sure. Go ahead.\"", "FIVE_QUESTIONS",
                "\"Is that necessary?\"", "A1.2",
                "Quit.", "A1.3");
        HISTORY.push("ASK_NAME");
        VISITED.add("ASK_NAME");
        return choose(questionGate);
    }

    static {
        // two small scenes that belong to the questions gate
        STORY.put("A1.2", Scene.of("""
                "If you don't want to answer, that's okay," Dakah says. "But it'll be hard for
                us to put in a good word for you." She lifts the paper. "So, shall I
                continue?\"""",
                "\"Sure.\"", "FIVE_QUESTIONS",
                "\"Sorry. Maybe another time.\"", "A1.2.B"));

        STORY.put("A1.2.B", Scene.of("""
                You came all the way here for another chance with Linah. Now you're sitting in
                her living room, turning down the one thing her roommates asked you to do.""",
                "Change your mind and take the questions.", "FIVE_QUESTIONS",
                "Leave anyway.", "A3"));

        STORY.put("A1.3", Scene.of("""
                "Are you sure?" Deree asks. "You've come so far.\"""",
                "\"Yes. I'm sure.\"", "A1.3.LOSE",
                "\"No. I'd like to go back.\"", "ASK_NAME"));

        STORY.put("A1.3.LOSE", Scene.ending("""
                "At least you know when to quit," Dakah says.

                YOU LOSE."""));
    }

    /**
     * The five-question challenge. Questions come from the HashMap pool, sorted
     * easy -> hard by merge sort, and none is ever repeated (HashSet).
     */
    private static String runFiveQuestions(boolean secondAttempt) throws InterruptedException {
        System.out.println();
        System.out.println("Dakah asks five questions. Topics in the pool: " + POOL.topics());

        List<Question> questions = POOL.draw(5);
        if (questions.size() < 5) {
            POOL.resetAsked();
            questions = POOL.draw(5);
        }

        int correct = 0;
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            Character answer = ask((i + 1) + "/5", q);
            if (answer == null) {
                return null;
            }
            if (answer == q.getAnswer()) {
                correct++;
            }
        }

        System.out.println("\nYou answered " + correct + " of " + questions.size() + " correctly.");

        if (correct >= 4) {
            return "WIN_LINAH";
        }
        if (correct == 3) {
            return secondAttempt ? "DEREE_MESSAGE" : "THREE_CORRECT";
        }
        return "LOSE_QUESTIONS";
    }

    /** Asks one question and returns the letter the player chose. */
    private static Character ask(String label, Question q) throws InterruptedException {
        System.out.println("\n[" + label + "] (" + q.getTopic()
                + ", difficulty " + q.getDifficulty() + ") " + q.getText());
        for (int i = 0; i < q.getOptions().length; i++) {
            System.out.println("  " + LETTERS.charAt(i) + ") " + q.getOptions()[i]);
        }
        while (true) {
            System.out.print("Answer (A-D): ");
            System.out.flush();

            InputLine line = input.take();
            if (line == END_OF_INPUT) {
                return null;
            }
            String text = line.text().toUpperCase(Locale.ROOT);
            if ("STACKS".equals(text)) {
                printPath();
                continue;
            }
            if (text.length() == 1 && LETTERS.indexOf(text) >= 0) {
                return text.charAt(0);
            }
            System.out.println("Please enter A, B, C, or D.");
        }
    }

    static {
        STORY.put("WIN_LINAH", Scene.ending("""
                Dakah looks impressed. "Well. We should call Kal and let her know how great
                you are." Deree is already reaching for her phone.

                YOU WIN - you've earned a second date with Linah."""));

        STORY.put("LOSE_QUESTIONS", Scene.ending("""
                Dakah sets the paper down. "I'm sorry. You're not who we were hoping for."

                YOU LOSE."""));

        STORY.put("THREE_CORRECT", Scene.of("""
                Dakah studies your results. "I'm sorry, but you seem more compatible with
                Deree than Linah."

                "No wonder I like him," Deree says.
                "You like everybody, Deree."

                "If he doesn't mind, he could take you out instead."

                You have a strong feeling this is another question.""",
                "\"If Deree's completely okay with it, then so am I.\"", "S",
                "\"I'm sorry, but I should go. I had a great time. Thank you.\"", "D",
                "\"I think Deree's great, but I don't think that's a good idea.\"", "K",
                "Say nothing. You honestly don't know what to do.", "R",
                "Quit.", "T"));

        STORY.put("S", Scene.ending("""
                "What?" Deree says. "No, it is not completely okay with me." She holds out her
                hand toward Dakah. "Please allow me the honor." "Gladly."

                YOU LOSE. Some players lose gracefully. You have managed to become the worst
                loser of all the losers in this game."""));

        STORY.put("D", Scene.of("""
                The girls exchange a look. "At least you're respectful," Dakah says.

                Deree nods. "We'll give you one more chance. Guess a number from one to
                five.\"""",
                "Guess a number.", "GUESS5"));

        STORY.put("K", Scene.of("""
                "Oh, that's sweet. Thank you," Deree says.

                "Look, you're making her blush," Dakah says. "Take her out. I insist. You
                barely had a date with Linah.\"""",
                "\"Okay, then.\"", "K.AGREE",
                "Quit.", "K.QUIT"));

        STORY.put("K.AGREE", Scene.ending("""
                Deree's smile disappears. "You're unbelievable. Dakah, hit the gold button."

                You smell something burning. Your hair.

                YOU LOSE."""));

        STORY.put("R", Scene.of("""
                "Well?" They both watch you. You were hoping silence might help. It hasn't.""",
                "Keep standing there, unsure what to say.", "R1",
                "\"I guess I could take you out.\"", "R2",
                "\"Maybe another time. I should get going.\"", "R3"));

        STORY.put("R1", Scene.ending("""
                "Second strike," Dakah says. "You're out."

                YOU LOSE."""));

        STORY.put("R2", Scene.ending("""
                "I don't think so," Deree says, and opens the door.

                YOU LOSE."""));

        STORY.put("R3", Scene.of("""
                They exchange a look. "Since you asked so nicely," Deree says, "we'll give you
                one last chance. Guess a number from one to five.\"""",
                "Guess a number.", "GUESS5"));

        STORY.put("T", Scene.ending("""
                "At least you know when to quit," Dakah says.

                YOU LOSE."""));

        STORY.put("DEREE_MESSAGE", Scene.ending("""
                You lose this round, but a message from Deree arrives:

                "We really do think you're a great person. You might have lost this round, but
                you're still a winner in our eyes. It was a pleasure getting to know you.\""""));

        STORY.put("GUESS_WIN", Scene.ending("""
                Deree grins and reaches for her phone. "We're calling Kal."

                YOU WIN - a remarkable comeback."""));

        STORY.put("GUESS_LOSE", Scene.ending("""
                "Sorry," Dakah says. "At least we like you."

                YOU LOSE."""));
    }

    // ------------------------------------------------------------------ Act 2

    /** Act 2 is scored: every thought and action adds or subtracts points. */
    private static String runAct2() throws InterruptedException {
        score = 0;
        HISTORY.push("ACT2");
        VISITED.add("ACT2");

        System.out.println("""

                ACT 2 - PUT IT OFF UNTIL LATER

                Exactly 6:15 a.m. The doorbell again. Roach still hasn't answered, so you drag
                yourself out of bed, ready to give whoever's there a piece of your mind.

                Then you open it. It's Linah. You'd completely forgotten about her.""");

        Integer pick = scored("What goes through your mind?", new String[]{
                "Has anyone ever taught this girl how a doorbell works? I heard her the first time.",
                "I can't believe she's standing there smiling like she was invited.",
                "I'm still half asleep. I don't know what to make of this.",
                "She barely smiled during our date. I hope she's not here to ask for a favor.",
                "Not this girl again.",
                "Aren't we in a good mood this morning?"
        }, new int[]{8, 3, 7, -5, 8, 7});
        if (pick == null) {
            return null;
        }

        System.out.println("""

                "Good morning. Sorry to wake you up, but -"

                Then it hits you. She left her phone in your car after dinner. You meant to
                drop it off the next day, and by Saturday you'd forgotten all about it.""");

        pick = scored("What do you think?", new String[]{
                "Four days, and she's only coming to look for it now?",
                "Who leaves their phone with a stranger for four days?",
                "Maybe she left it on purpose."
        }, new int[]{7, -1, 2});
        if (pick == null) {
            return null;
        }

        System.out.println("""

                THE SEARCH

                Left drawer: no phone. Right drawer: no phone. Roach's room, your room, the
                kitchen - nothing. Roach is at Filler's and neither of them answers a phone at
                6:15 in the morning.

                When you come back, Linah is standing in the middle of the living room. She
                doesn't look upset. You don't know what to say to her.""");

        pick = scored("What do you consider doing?", new String[]{
                "Tell the truth and apologize.",
                "Say nothing. Wait for her to speak.",
                "Stall. Call someone and buy yourself some time.",
                "Apologize and make up a story about a double shift and Roach borrowing your car."
        }, new int[]{9, 5, -5, 3});
        if (pick == null) {
            return null;
        }

        System.out.println("""

                THE LAB PROJECT

                "I'm guessing you don't know where my phone is. Great. Now I have to do the
                whole lab over again. My project's due tomorrow, and it's worth half my grade.
                Three days. You could've left it with the doorman, you know."

                She stops abruptly and looks at you.""");

        pick = scored("What goes through your mind?", new String[]{
                "Did she just say I'm not decent enough? She doesn't even know me.",
                "There's this thing called cloud storage.",
                "I shouldn't have opened the door.",
                "The nerve of this girl.",
                "Why didn't I think of the doorman?"
        }, new int[]{-1, -3, 0, -3, 5});
        if (pick == null) {
            return null;
        }

        System.out.println("""

                "Did you lose it, or did you misplace it?"

                "It was in that drawer by the door. I'm sorry. Maybe Roach knows. He doesn't
                pick up until after nine."

                "What do you suggest we do, then?\"""");

        Integer plan = scored("What do you say?", new String[]{
                "Ask her to stay until Roach gets back.",
                "Offer to go to Filler's now while she waits or comes back later.",
                "Ask if she wants to come with you to Filler's.",
                "Tell her she'll have to come back after Roach gets home.",
                "Give her a choice: come back at 10:30, or you go to Filler's now."
        }, new int[]{0, 0, 0, 0, 0});
        if (plan == null) {
            return null;
        }

        System.out.println("\nYour score so far: " + score);
        System.out.println("\nTHE MESSENGER'S VERDICT");

        Boolean wantsDate = yesNo("Do you want another date with Linah? (Y/N): ");
        if (wantsDate == null) {
            return null;
        }

        // The win/lose matrix straight from the script.
        if (wantsDate) {
            if (plan == 1 || plan == 3) {
                System.out.println("""

                        "Maybe you have a chance with her. Answer ten questions, and we'll find
                        out.\"""");
                Boolean tryIt = yesNo("Do you want to try? (Y/N): ");
                if (tryIt == null) {
                    return null;
                }
                if (!tryIt) {
                    return "ACT2_LOSE_UNSURE";
                }
                return runTenQuestions();
            }
            if (plan == 2) {
                return "ACT2_LOSE_MISSED";
            }
            if (plan == 4) {
                return "ACT2_LOSE_NOT_READY";
            }
            return "ACT2_WIN_NICE_MOVE";
        }

        if (plan == 1 || plan == 3) {
            return "ACT2_LOSE_CONFUSING";
        }
        if (plan == 2) {
            return "ACT2_WIN_NOT_YOUR_TYPE";
        }
        if (plan == 4) {
            return "ACT2_LOSE_DISQUALIFIED";
        }
        return "ACT2_WIN_OFFERED_HELP";
    }

    /** Prints a scored list, adds the points, and returns the 1-based choice. */
    private static Integer scored(String prompt, String[] options, int[] points)
            throws InterruptedException {
        System.out.println();
        System.out.println(prompt);
        for (int i = 0; i < options.length; i++) {
            System.out.println("  " + (i + 1) + ". " + options[i]);
        }
        while (true) {
            System.out.print("Your choice (1-" + options.length + "): ");
            System.out.flush();

            InputLine line = input.take();
            if (line == END_OF_INPUT) {
                return null;
            }
            String command = handleCommand(line.text());
            if ("QUIT".equals(command)) {
                return null;
            }
            if (command != null) {
                continue;
            }
            try {
                int choice = Integer.parseInt(line.text());
                if (choice >= 1 && choice <= options.length) {
                    score += points[choice - 1];
                    if (points[choice - 1] != 0) {
                        System.out.println("(" + (points[choice - 1] > 0 ? "+" : "")
                                + points[choice - 1] + " points, total " + score + ")");
                    }
                    return choice;
                }
            } catch (NumberFormatException ignored) {
                // fall through
            }
            System.out.println("Please enter a number from 1 to " + options.length + ".");
        }
    }

    private static Boolean yesNo(String prompt) throws InterruptedException {
        while (true) {
            System.out.print(prompt);
            System.out.flush();

            InputLine line = input.take();
            if (line == END_OF_INPUT) {
                return null;
            }
            String text = line.text().toUpperCase(Locale.ROOT);
            if (text.equals("Y") || text.equals("YES")) {
                return true;
            }
            if (text.equals("N") || text.equals("NO")) {
                return false;
            }
            System.out.println("Please enter Y or N.");
        }
    }

    /** The ten-question version of the challenge, used by the Messenger. */
    private static String runTenQuestions() throws InterruptedException {
        POOL.resetAsked();
        List<Question> questions = new ArrayList<>(POOL.draw(10));
        int correct = 0;
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            Character answer = ask((i + 1) + "/" + questions.size(), q);
            if (answer == null) {
                return null;
            }
            if (answer == q.getAnswer()) {
                correct++;
            }
        }
        int asked = questions.size();
        System.out.println("\nYou answered " + correct + " of " + asked + " correctly.");

        if (correct >= asked - 1) {
            return "ACT2_WIN_PERFECT";
        }
        if (correct >= asked - 3) {
            return "ACT2_WIN_DATE";
        }
        return "ACT2_LOSE_NOT_RIGHT";
    }

    static {
        STORY.put("ACT2_WIN_PERFECT", Scene.ending(
                "\"You and Linah are a perfect match.\" YOU GET ANOTHER DATE!"));
        STORY.put("ACT2_WIN_DATE", Scene.ending("YOU GET ANOTHER DATE!"));
        STORY.put("ACT2_LOSE_NOT_RIGHT", Scene.ending(
                "\"Sorry. The Messenger doesn't think you're right for her.\" YOU LOSE."));
        STORY.put("ACT2_LOSE_UNSURE", Scene.ending(
                "\"Seems like you don't know what you want.\" YOU LOSE."));
        STORY.put("ACT2_LOSE_MISSED", Scene.ending("\"You've missed your chance.\" YOU LOSE."));
        STORY.put("ACT2_LOSE_NOT_READY", Scene.ending(
                "The Messenger thinks you're not ready to date anyone. YOU LOSE."));
        STORY.put("ACT2_WIN_NICE_MOVE", Scene.ending("\"Nice move.\" YOU GET ANOTHER DATE!"));
        STORY.put("ACT2_LOSE_CONFUSING", Scene.ending(
                "\"You're confusing the Messenger.\" YOU LOSE."));
        STORY.put("ACT2_WIN_NOT_YOUR_TYPE", Scene.ending("""
                You know she isn't your type, but you're still making sure she gets her phone
                back. YOU WIN."""));
        STORY.put("ACT2_LOSE_DISQUALIFIED", Scene.ending(
                "The Messenger thinks you don't qualify for this game. YOU LOSE."));
        STORY.put("ACT2_WIN_OFFERED_HELP", Scene.ending("""
                Looks like Linah likes you. You don't feel the same way, but you've offered to
                help. YOU WIN."""));
    }

    // ------------------------------------------------------------ number guess

    /** Called from main's switch for the two number-guessing nodes. */
    private static String guessNumber(int upperBound, String onWin, String onLose)
            throws InterruptedException {
        int secret = RANDOM.nextInt(upperBound) + 1;
        while (true) {
            System.out.print("Guess a number from 1 to " + upperBound + ": ");
            System.out.flush();

            InputLine line = input.take();
            if (line == END_OF_INPUT) {
                return null;
            }
            try {
                int guess = Integer.parseInt(line.text());
                if (guess >= 1 && guess <= upperBound) {
                    System.out.println("The number was " + secret + ".");
                    return guess == secret ? onWin : onLose;
                }
            } catch (NumberFormatException ignored) {
                // fall through
            }
            System.out.println("Please enter a number from 1 to " + upperBound + ".");
        }
    }

    // ------------------------------------------------------------------ input

    /** QUEUE: a daemon thread reads stdin into a blocking queue so the timer can tick. */
    private static BlockingQueue<InputLine> startInputReader() {
        BlockingQueue<InputLine> queue = new LinkedBlockingQueue<>();

        Thread reader = new Thread(() -> {
            try (Scanner scanner = new Scanner(System.in)) {
                while (scanner.hasNextLine()) {
                    queue.add(new InputLine(scanner.nextLine().strip(), System.nanoTime()));
                }
            } finally {
                queue.add(END_OF_INPUT);
            }
        }, "console-input");
        reader.setDaemon(true);
        reader.start();
        return queue;
    }

    static {
        STORY.put("1.DAKAH_OPENS", Scene.of("""
                You knock. Dakah opens the door anyway. "Well, look who decided to take his
                chances." She steps aside and lets you in.""",
                "Go inside.", "1.E"));
    }
}
