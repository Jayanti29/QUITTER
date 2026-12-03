package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.*;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;

import java.time.LocalTime;
import java.util.List;

/**
 * Editable Smart Timetable + Habit Tracker with drag-and-drop time-slot swapping,
 * default 8:15 AM–4:15 PM College routine loader, and missed-activity rescheduling.
 */
public class TimetableView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final VBox rootBox = new VBox(18);
    private final VBox eventsListBox = new VBox(10);
    private final VBox habitsListBox = new VBox(8);
    private final Label statusLabel = new Label();

    private final TextField titleField = new TextField();
    private final ComboBox<String> categoryBox = new ComboBox<>();
    private final TextField startField = new TextField("16:30");
    private final TextField endField = new TextField("17:15");
    private final TextField notesField = new TextField();
    private final TextField habitTitleField = new TextField();

    public TimetableView(QuitterApiClient apiClient) {
        this.apiClient = apiClient;
        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);
        buildLayout();
        refresh();
    }

    private void buildLayout() {
        Label title = new Label("My Smart Timetable & Habits");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Drag one schedule card onto another to swap their time slots, or reschedule missed items with one click.");
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("muted-label");

        Button seedBtn = new Button("Load College Routine (8:15 AM–4:15 PM)");
        seedBtn.getStyleClass().add("secondary-btn");
        seedBtn.setOnAction(e -> seedCollegeRoutine());

        statusLabel.getStyleClass().add("muted-label");

        // Add event form
        VBox addCard = new VBox(10);
        addCard.getStyleClass().add("card");
        Label addTitle = new Label("Add Routine Block");
        addTitle.getStyleClass().add("card-title");

        categoryBox.getItems().addAll("COLLEGE", "WORK", "STUDY", "EXERCISE", "MEAL", "MEDITATION", "HOBBY", "BREAK", "SLEEP");
        categoryBox.setValue("STUDY");
        titleField.setPromptText("Activity name (e.g. Evening Walk, Coding Practice)");
        notesField.setPromptText("Optional reminder note");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        ColumnConstraints lc1 = new ColumnConstraints(105);
        ColumnConstraints vc1 = new ColumnConstraints(160, 220, Double.MAX_VALUE);
        vc1.setHgrow(Priority.ALWAYS);
        ColumnConstraints lc2 = new ColumnConstraints(100);
        ColumnConstraints vc2 = new ColumnConstraints(150, 180, Double.MAX_VALUE);
        vc2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(lc1, vc1, lc2, vc2);
        grid.addRow(0, new Label("Activity:"), titleField, new Label("Category:"), categoryBox);
        grid.addRow(1, new Label("Start (HH:mm):"), startField, new Label("End (HH:mm):"), endField);
        grid.add(new Label("Notes:"), 0, 2);
        grid.add(notesField, 1, 2, 3, 1);

        Button addBtn = new Button("Add to Timetable");
        addBtn.getStyleClass().add("primary-btn");
        addBtn.setOnAction(e -> addEvent());

        addCard.getChildren().addAll(addTitle, grid, new FlowPane(10, 8, addBtn, seedBtn), statusLabel);

        // Schedule list
        VBox scheduleCard = new VBox(10);
        scheduleCard.getStyleClass().add("card");
        Label sTitle = new Label("Daily Schedule (Drag & Drop cards to swap slots)");
        sTitle.getStyleClass().add("card-title");
        scheduleCard.getChildren().addAll(sTitle, eventsListBox);

        // Habits card
        VBox habitCard = new VBox(10);
        habitCard.getStyleClass().add("card-lavender");
        Label hTitle = new Label("Daily Healthy Habits");
        hTitle.getStyleClass().add("card-title");
        habitTitleField.setPromptText("New habit (e.g. Morning water, 5-min walk after lunch)");
        Button addHabitBtn = new Button("Add Habit");
        addHabitBtn.getStyleClass().add("primary-btn");
        addHabitBtn.setOnAction(e -> addHabit());
        HBox hInput = new HBox(10, habitTitleField, addHabitBtn);
        HBox.setHgrow(habitTitleField, Priority.ALWAYS);
        habitCard.getChildren().addAll(hTitle, hInput, habitsListBox);

        rootBox.getChildren().addAll(title, subtitle, addCard, scheduleCard, habitCard);
    }

    public final void refresh() {
        Thread.startVirtualThread(() -> {
            try {
                List<TimetableEventResponse> events = apiClient.getTimetable();
                List<HabitResponse> habits = apiClient.getHabits();
                Platform.runLater(() -> {
                    renderEvents(events);
                    renderHabits(habits);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }

    private void renderEvents(List<TimetableEventResponse> events) {
        eventsListBox.getChildren().clear();
        if (events.isEmpty()) {
            Label empty = new Label("No routine blocks yet. Click 'Load College Routine' or add your own above.");
            empty.getStyleClass().add("muted-label");
            eventsListBox.getChildren().add(empty);
            return;
        }
        for (TimetableEventResponse ev : events) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-item-card-pink");

            Label timeLbl = new Label(ev.startTime() + " – " + ev.endTime());
            timeLbl.setStyle("-fx-font-weight: bold; -fx-min-width: 115;");

            VBox info = new VBox(2,
                    new Label(ev.title() + " [" + ev.category() + "]"),
                    new Label(ev.notes() != null && !ev.notes().isBlank() ? ev.notes() : (ev.completed() ? "Completed 🌸" : "Scheduled"))
            );
            HBox.setHgrow(info, Priority.ALWAYS);

            Button doneBtn = new Button(ev.completed() ? "Done ✓" : "Complete");
            doneBtn.getStyleClass().add(ev.completed() ? "success-btn" : "secondary-btn");
            doneBtn.setOnAction(e -> toggleComplete(ev));

            Button shiftBtn = new Button("+30m");
            shiftBtn.getStyleClass().add("secondary-btn");
            shiftBtn.setOnAction(e -> rescheduleShift(ev, 30));

            Button delBtn = new Button("Delete");
            delBtn.getStyleClass().add("secondary-btn");
            delBtn.setOnAction(e -> deleteEvent(ev.id()));

            row.getChildren().addAll(timeLbl, info, doneBtn, shiftBtn, delBtn);

            // Drag-and-drop time-slot swap
            row.setOnDragDetected(event -> {
                Dragboard db = row.startDragAndDrop(TransferMode.MOVE);
                ClipboardContent cc = new ClipboardContent();
                cc.putString(String.valueOf(ev.id()));
                db.setContent(cc);
                event.consume();
            });
            row.setOnDragOver(event -> {
                if (event.getGestureSource() != row && event.getDragboard().hasString()) {
                    event.acceptTransferModes(TransferMode.MOVE);
                }
                event.consume();
            });
            row.setOnDragDropped(event -> {
                Dragboard db = event.getDragboard();
                if (db.hasString()) {
                    long sourceId = Long.parseLong(db.getString());
                    events.stream().filter(item -> item.id() == sourceId).findFirst().ifPresent(src -> swapSlots(src, ev));
                    event.setDropCompleted(true);
                }
                event.consume();
            });

            eventsListBox.getChildren().add(row);
        }
    }

    private void renderHabits(List<HabitResponse> habits) {
        habitsListBox.getChildren().clear();
        if (habits.isEmpty()) {
            Label empty = new Label("Add small daily anchor habits (like hydrating after waking up).");
            empty.getStyleClass().add("muted-label");
            habitsListBox.getChildren().add(empty);
            return;
        }
        for (HabitResponse h : habits) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-item-card");
            Label lbl = new Label(h.title() + " · Streak: " + h.currentStreak() + "d");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Button btn = new Button(h.completedToday() ? "Completed Today 🌸" : "Mark Done");
            btn.getStyleClass().add(h.completedToday() ? "success-btn" : "secondary-btn");
            btn.setDisable(h.completedToday());
            btn.setOnAction(e -> Thread.startVirtualThread(() -> {
                apiClient.completeHabit(h.id());
                Platform.runLater(this::refresh);
            }));
            row.getChildren().addAll(lbl, sp, btn);
            habitsListBox.getChildren().add(row);
        }
    }

    private void swapSlots(TimetableEventResponse a, TimetableEventResponse b) {
        Thread.startVirtualThread(() -> {
            try {
                apiClient.rescheduleEvent(a.id(), new RescheduleRequest(b.startTime(), b.endTime(), b.specificDate(), b.dayOfWeek()));
                apiClient.rescheduleEvent(b.id(), new RescheduleRequest(a.startTime(), a.endTime(), a.specificDate(), a.dayOfWeek()));
                Platform.runLater(() -> {
                    statusLabel.setText("Swapped time slots for '" + a.title() + "' and '" + b.title() + "'.");
                    refresh();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }

    private void addEvent() {
        if (titleField.getText().isBlank()) {
            statusLabel.setText("Please enter an activity title.");
            return;
        }
        LocalTime start = LocalTime.parse(startField.getText().trim());
        LocalTime end = LocalTime.parse(endField.getText().trim());
        Thread.startVirtualThread(() -> {
            try {
                apiClient.createEvent(new TimetableEventRequest(
                        titleField.getText().trim(), categoryBox.getValue(), null, null,
                        start, end, true, false, false, 10, notesField.getText().trim()));
                Platform.runLater(() -> {
                    titleField.clear();
                    notesField.clear();
                    statusLabel.setText("Added to timetable!");
                    refresh();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }

    private void seedCollegeRoutine() {
        Thread.startVirtualThread(() -> {
            try {
                apiClient.seedCollegeRoutine();
                Platform.runLater(() -> {
                    statusLabel.setText("Loaded daily College routine template.");
                    refresh();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }

    private void toggleComplete(TimetableEventResponse ev) {
        Thread.startVirtualThread(() -> {
            apiClient.updateEvent(ev.id(), new TimetableEventRequest(
                    ev.title(), ev.category(), ev.dayOfWeek(), ev.specificDate(),
                    ev.startTime(), ev.endTime(), ev.recurring(), !ev.completed(), false,
                    ev.reminderMinutesBefore(), ev.notes()));
            Platform.runLater(this::refresh);
        });
    }

    private void rescheduleShift(TimetableEventResponse ev, int minutes) {
        Thread.startVirtualThread(() -> {
            apiClient.rescheduleEvent(ev.id(), new RescheduleRequest(
                    ev.startTime().plusMinutes(minutes), ev.endTime().plusMinutes(minutes),
                    ev.specificDate(), ev.dayOfWeek()));
            Platform.runLater(() -> {
                statusLabel.setText("Rescheduled '" + ev.title() + "' forward by " + minutes + " minutes.");
                refresh();
            });
        });
    }

    private void deleteEvent(Long id) {
        Thread.startVirtualThread(() -> {
            apiClient.deleteEvent(id);
            Platform.runLater(this::refresh);
        });
    }

    private void addHabit() {
        if (habitTitleField.getText().isBlank()) return;
        String text = habitTitleField.getText().trim();
        Thread.startVirtualThread(() -> {
            apiClient.createHabit(new HabitRequest(text, "WELLNESS"));
            Platform.runLater(() -> {
                habitTitleField.clear();
                refresh();
            });
        });
    }
}
