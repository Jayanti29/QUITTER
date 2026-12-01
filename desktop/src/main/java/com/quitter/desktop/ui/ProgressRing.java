package com.quitter.desktop.ui;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;

/**
 * Animated circular progress ring for daily smoke-free journey visualization.
 */
public class ProgressRing extends StackPane {

    private final Arc progressArc = new Arc();
    private final Label centerTitle = new Label("Day 0");
    private final Label centerSub = new Label("0%");
    private final DoubleProperty progress = new SimpleDoubleProperty(0.0);

    public ProgressRing(double radius) {
        double size = radius * 2 + 24;
        setPrefSize(size, size);
        setMinSize(size, size);
        setMaxSize(size, size);

        Circle track = new Circle(radius);
        track.setFill(Color.TRANSPARENT);
        track.setStroke(Color.web("#E9E1F8"));
        track.setStrokeWidth(12);

        progressArc.setRadiusX(radius);
        progressArc.setRadiusY(radius);
        progressArc.setStartAngle(90);
        progressArc.setType(ArcType.OPEN);
        progressArc.setFill(Color.TRANSPARENT);
        progressArc.setStroke(Color.web("#D88FB6"));
        progressArc.setStrokeWidth(12);
        progressArc.setStrokeLineCap(StrokeLineCap.ROUND);
        progressArc.lengthProperty().bind(progress.multiply(-360.0));

        centerTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        centerSub.setStyle("-fx-font-size: 12px; -fx-opacity: 0.8;");
        VBox centerBox = new VBox(2, centerTitle, centerSub);
        centerBox.setAlignment(Pos.CENTER);

        getChildren().addAll(track, progressArc, centerBox);
    }

    public void animateTo(double targetFraction, String titleText, String subText, Color accentColor) {
        double clamped = Math.max(0.0, Math.min(1.0, targetFraction));
        centerTitle.setText(titleText);
        centerSub.setText(subText);
        progressArc.setStroke(accentColor);

        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(progress, 0.0)),
                new KeyFrame(Duration.millis(750), new KeyValue(progress, clamped))
        );
        timeline.play();
    }
}
