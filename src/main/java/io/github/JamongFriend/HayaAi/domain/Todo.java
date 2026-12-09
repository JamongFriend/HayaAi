package io.github.JamongFriend.HayaAi.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Todo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    private LocalDate dueDate;   // 마감일 (없으면 null)

    private boolean done;

    protected Todo() {
    }

    public Todo(String title, LocalDate dueDate) {
        this.title = title;
        this.dueDate = dueDate;
        this.done = false;
    }

    public void complete() {
        this.done = true;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public LocalDate getDueDate() { return dueDate; }
    public boolean isDone() { return done; }

    @Override
    public String toString() {
        return "#" + id + " " + title
                + (dueDate != null ? " (마감: " + dueDate + ")" : "")
                + (done ? " [완료]" : "");
    }
}
