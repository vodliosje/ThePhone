package org.example;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DATA STRUCTURE 1: HashMap  -> questions grouped by topic.
 * DATA STRUCTURE 2: HashSet  -> ids of questions already asked, so a replay
 *                               never repeats a question.
 * SORTING ALGORITHM: merge sort, written by hand (no Collections.sort),
 *                    used to order the questions easy -> hard before asking.
 */
public class QuestionPool {

    private final Map<String, List<Question>> byTopic = new HashMap<>();
    private final Set<String> alreadyAsked = new HashSet<>();

    public QuestionPool() {
        add(new Question("Algorithms", 2,
                "What is the worst-case time complexity of quicksort?",
                new String[]{"O(n)", "O(n log n)", "O(n^2)", "O(log n)"}, 'C'));
        add(new Question("Algorithms", 1,
                "What is the worst-case time complexity of linear search?",
                new String[]{"O(1)", "O(log n)", "O(n)", "O(n^2)"}, 'C'));
        add(new Question("Algorithms", 3,
                "Which sort is stable and always runs in O(n log n)?",
                new String[]{"Quick sort", "Merge sort", "Bubble sort", "Heap sort"}, 'B'));
        add(new Question("Algorithms", 4,
                "Binary search requires the input to be:",
                new String[]{"Sorted", "Unique", "Hashed", "Reversed"}, 'A'));

        add(new Question("Data Structures", 1,
                "Which data structure is First In, First Out?",
                new String[]{"Stack", "Queue", "Hash set", "Tree"}, 'B'));
        add(new Question("Data Structures", 2,
                "Which data structure is Last In, First Out?",
                new String[]{"Queue", "Linked list", "Stack", "Hash map"}, 'C'));
        add(new Question("Data Structures", 3,
                "Average time to look up a key in a hash map?",
                new String[]{"O(1)", "O(n)", "O(log n)", "O(n^2)"}, 'A'));
        add(new Question("Data Structures", 4,
                "What does a priority queue return first?",
                new String[]{"The oldest item", "A random item",
                        "The highest-priority item", "The newest item"}, 'C'));
        add(new Question("Data Structures", 5,
                "A hash set does NOT allow:",
                new String[]{"Null values", "Duplicates", "Iteration", "Removal"}, 'B'));

        add(new Question("Math", 1,
                "What is 2^10?",
                new String[]{"512", "1000", "1024", "2048"}, 'C'));
        add(new Question("Math", 2,
                "log2(64) = ?",
                new String[]{"5", "6", "7", "8"}, 'B'));
        add(new Question("Math", 3,
                "How many ways can you order 4 distinct items?",
                new String[]{"12", "16", "24", "64"}, 'C'));
    }

    private void add(Question q) {
        // computeIfAbsent keeps the HashMap of topic -> list of questions tidy.
        byTopic.computeIfAbsent(q.getTopic(), topic -> new ArrayList<>()).add(q);
    }

    public Set<String> topics() {
        return byTopic.keySet();
    }

    /**
     * Returns up to howMany unasked questions, sorted easy -> hard by merge sort.
     * Every question returned is recorded in the HashSet so it is not asked twice.
     */
    public List<Question> draw(int howMany) {
        List<Question> available = new ArrayList<>();
        for (String topic : byTopic.keySet()) {
            for (Question q : byTopic.get(topic)) {
                if (!alreadyAsked.contains(idOf(q))) {
                    available.add(q);
                }
            }
        }

        List<Question> sorted = mergeSort(available);

        List<Question> drawn = new ArrayList<>();
        for (int i = 0; i < sorted.size() && drawn.size() < howMany; i++) {
            Question q = sorted.get(i);
            drawn.add(q);
            alreadyAsked.add(idOf(q));
        }
        return drawn;
    }

    /** One specific question, by topic and exact text. Used for the quicksort challenge. */
    public Question find(String topic, String startsWith) {
        for (Question q : byTopic.getOrDefault(topic, new ArrayList<>())) {
            if (q.getText().startsWith(startsWith)) {
                alreadyAsked.add(idOf(q));
                return q;
            }
        }
        return null;
    }

    public void resetAsked() {
        alreadyAsked.clear();
    }

    public int askedCount() {
        return alreadyAsked.size();
    }

    private static String idOf(Question q) {
        return q.getTopic() + "|" + q.getText();
    }

    // ---------------- MERGE SORT (hand written, sorts by difficulty) ----------------

    public static List<Question> mergeSort(List<Question> list) {
        if (list.size() <= 1) {
            return new ArrayList<>(list);
        }
        int middle = list.size() / 2;

        List<Question> left = new ArrayList<>();
        for (int i = 0; i < middle; i++) {
            left.add(list.get(i));
        }
        List<Question> right = new ArrayList<>();
        for (int i = middle; i < list.size(); i++) {
            right.add(list.get(i));
        }

        return merge(mergeSort(left), mergeSort(right));
    }

    private static List<Question> merge(List<Question> left, List<Question> right) {
        List<Question> result = new ArrayList<>();
        int i = 0;
        int j = 0;

        while (i < left.size() && j < right.size()) {
            if (left.get(i).getDifficulty() <= right.get(j).getDifficulty()) {
                result.add(left.get(i));
                i++;
            } else {
                result.add(right.get(j));
                j++;
            }
        }
        while (i < left.size()) {
            result.add(left.get(i));
            i++;
        }
        while (j < right.size()) {
            result.add(right.get(j));
            j++;
        }
        return result;
    }
}
