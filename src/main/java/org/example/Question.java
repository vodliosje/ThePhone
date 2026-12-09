package org.example;

/**
 * One multiple-choice question from the question pool.
 * difficulty is 1 (easy) to 5 (hard) and is what the sorting algorithm sorts on.
 */
public class Question {
    private final String topic;
    private final int difficulty;
    private final String text;
    private final String[] options;
    private final char answer;

    public Question(String topic, int difficulty, String text, String[] options, char answer) {
        this.topic = topic;
        this.difficulty = difficulty;
        this.text = text;
        this.options = options;
        this.answer = answer;
    }

    public String getTopic() {
        return topic;
    }

    public int getDifficulty() {
        return difficulty;
    }

    public String getText() {
        return text;
    }

    public String[] getOptions() {
        return options;
    }

    public char getAnswer() {
        return answer;
    }
}
