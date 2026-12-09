import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

class Main {
    private static final int QUIZ_SCENE_ID = 5;
    private static final int DAKAH_SCENE_ID = 6;
    private static final int DEREE_SCENE_ID = 7;
    private static final int TIME_LIMIT_SECONDS = 31;
    private static final String QUIZ_OPTIONS = "ABCD";
    private static final InputLine END_OF_INPUT = new InputLine("", 0);

    static class Scene {
        final String text;
        final String[] choices;
        final int[] nextSceneIds;

        Scene(String text, String[] choices, int[] nextSceneIds) {
            this.text = text;
            this.choices = choices;
            this.nextSceneIds = nextSceneIds;
        }
    }

    private record InputLine(String text, long receivedAt) {}

    public static void main(String[] args) throws InterruptedException {
        var story = Map.of(
                1, new Scene(
                        """
                        The Phone
        
                        You know it can’t be your car stereo. For one thing, you hate that song.
        
                        You figure it must be coming from the street, but you’re driving through a quiet neighborhood, and it’s almost ten at night.
        
                        A few minutes later, the song starts again. This time, it isn’t soft or distant. It’s loud, grating, and definitely coming from inside your car.
                        Then it hits you.
                        Her phone.
                        The girl you just had dinner with must have left it behind.
        
                        Under different circumstances, this would have been a great excuse to see her again. Unfortunately, you’re almost halfway home, and seeing her again is the last thing you want to do.
        
                        If only you knew what you’d said or done to offend her. Everything had been going so well. Then, without warning, she’d shut down. For the rest of the evening, you could barely get a word out of her.
                        The fifteen-minute drive back to her place had been murder.
        
                        The phone starts ringing again. You reach over to silence it, then hesitate.
                        You’ll have to return it sooner or later.
                        Unless…
                        Your window happens to be open, and the phone somehow finds its way out.
                        Out of your car.
                        Out of your life.
                        """,
                        new String[]{"Make a U-turn and return the phone", "Put it off until later", "Throw it out"},
                        new int[]{2, 3, 4}
                ),

                2, new Scene(
                        """
                        “Two seconds,” you tell yourself. “Knock on the door. Hand the phone to whoever answers. Leave.”
                        Simple.
        
                        Then you remember the roommates.
                        “Please let it be the other one,” you mutter. “Not the one who kept staring at me funny.”
        
                        There is one way to avoid her: answer one of her challenge questions.
                        A heads-up: she’s big on coding, data structures, algorithms, and math.
                        """,
                        new String[]{"Take the challenge and avoid Dakah", "Take your chances. You’ll only have to deal with her for a second."},
                        new int[]{QUIZ_SCENE_ID, DAKAH_SCENE_ID}
                ),

                3, new Scene(
                        """
                        You don’t know what woke you up. Your room is still dark. You reach for your phone and check the time with one eye barely open.
                        Exactly 6:15 a.m.
        
                        You stayed up late and meant to sleep in. But then you hear it again.
                        That must be what woke you up. Is that what your doorbell sounds like? You’ve never heard it before.
        
                        Who could be here at this hour? Your roommate, Roach, has a key. Had a key. Better yet, the door is never locked, and neither your friends nor Roach’s bother knocking. They certainly don’t come over this early. If they’re here at this hour, it’s because they never left.
        
                        You try to ignore the ringing, but it keeps going.
                        Maybe you should let Roach suffer through this. Nothing good can be waiting outside at 6:15 in the morning.
        
                        The bell rings again. Roach still hasn’t answered. He must have decided you’d get it.
                        You drag yourself out of bed, ready to give whoever’s behind that door a piece of your mind.
        
                        Then you open it.
                        It’s the girl.
                        You’d completely forgotten about her.
                        What’s she doing here? And at this hour?
                        """,
                        new String[]{},
                        new int[]{}
                ),

                4, new Scene(
                        """
                        You let out a long sigh of relief.
                        The phone is gone. You’ll never have to see the girl again.
                        “Good ridd—”
                        Thud.
        
                        Something hits the back of your car.
                        You glance in the rearview mirror. A large truck is right behind you.
                        Then it hits you again.
        
                        The driver isn’t trying to get your attention. He’s trying to push you off the road.
        
                        What’s this guy’s problem?
                        You speed up.
        
                        A few seconds later, you check the mirror again.
                        No truck.
                        You breathe a little easier.
        
                        Then you look to your left.
                        He isn’t behind you anymore.
                        He’s beside you, leaning on his horn, shouting insults, and gesturing furiously for you to pull over.
                        """,
                        new String[]{},
                        new int[]{}
                ),

                QUIZ_SCENE_ID, new Scene(
                        """
                        “You want to avoid me, huh? Fine. What’s the worst-case time complexity of linear search?”
                        """,
                        new String[]{"O(1)", "O(log n)", "O(n)", "O(n²)"},
                        new int[]{DAKAH_SCENE_ID, DAKAH_SCENE_ID, DEREE_SCENE_ID, DAKAH_SCENE_ID}
                ),

                DAKAH_SCENE_ID, new Scene(
                        """
                        You knock.
                        Guess who opens the door?
                        Dakah.
                        """,
                        new String[]{},
                        new int[]{}
                ),

                DEREE_SCENE_ID, new Scene(
                        """
                        A message appears.
                        “Next time, it won’t be this easy.”
        
                        You knock.
                        Deree opens the door.
                        """,
                        new String[]{},
                        new int[]{}
                )
        );

        BlockingQueue<InputLine> input = startInputReader();
        Integer currentSceneId = 1;
        while (currentSceneId != null) {
            Scene current = story.get(currentSceneId);
            System.out.println("\n" + current.text);

            if (current.choices.length == 0) {
                break;
            }

            if (currentSceneId == QUIZ_SCENE_ID) {
                currentSceneId = runTimedQuiz(current, input);
            } else {
                currentSceneId = chooseNextScene(current, input);
            }
        }
    }

    private static BlockingQueue<InputLine> startInputReader() {
        BlockingQueue<InputLine> input = new LinkedBlockingQueue<>();

        Thread reader = new Thread(() -> {
            try (var scanner = new Scanner(System.in)) {
                while (scanner.hasNextLine()) {
                    String line = scanner.nextLine();
                    input.add(new InputLine(line.strip(), System.nanoTime()));
                }
            } finally {
                input.add(END_OF_INPUT);
            }
        }, "console-input");
        reader.setDaemon(true);
        reader.start();
        return input;
    }

    private static Integer chooseNextScene(Scene scene, BlockingQueue<InputLine> input)
            throws InterruptedException {
        System.out.println("Select a choice to continue.");
        for (int i = 0; i < scene.choices.length; i++) {
            System.out.println((i + 1) + ". " + scene.choices[i]);
        }
        while (true) {
            System.out.print("Enter your choice (1–" + scene.choices.length + "): ");
            System.out.flush();

            InputLine answer = input.take();
            if (answer == END_OF_INPUT) {
                return null;
            }

            try {
                int choice = Integer.parseInt(answer.text());
                if (choice >= 1 && choice <= scene.choices.length) {
                    return scene.nextSceneIds[choice - 1];
                }
            } catch (NumberFormatException ignored) {

            }
            System.out.println("Please enter a number from 1 to " + scene.choices.length + ".");
        }
    }

    private static Integer runTimedQuiz(Scene scene, BlockingQueue<InputLine> input)
            throws InterruptedException {
        for (int i = 0; i < scene.choices.length; i++) {
            System.out.println(QUIZ_OPTIONS.charAt(i) + ") " + scene.choices[i]);
        }
        System.out.println("\nYou have " + TIME_LIMIT_SECONDS + " seconds and one attempt.");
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
            if (answer.receivedAt() - deadline > 0) {
                break;
            }

            String letter = answer.text().toUpperCase(Locale.ROOT);
            if (letter.length() == 1) {
                int selected = QUIZ_OPTIONS.indexOf(letter);
                if (selected >= 0) {
                    System.out.println();
                    return scene.nextSceneIds[selected];
                }
            }
            System.out.println("\nPlease enter A, B, C, or D. The timer is still running.");
        }

        System.out.println("\nTime’s up!");
        return DAKAH_SCENE_ID;
    }
}
