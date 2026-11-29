package ui;

import game.Difficulty;
import game.Puzzle;
import game.SudokuGame;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import static game.Difficulty.EASY;

/**
 * Klasse für die Grafische Oberfläche von Sudoku.
 * SudokuApp erbt Application von JavaFX
 */
public class SudokuApp extends Application {
	@Override
	public void start(Stage primaryStage) throws Exception {
		primaryStage.setTitle("Mutex");
		BorderPane rahmen = new BorderPane();

		SudokuController controller = new SudokuController();
		rahmen.setCenter(controller.createGame());

		Scene scene = new Scene(rahmen, 900, 650);
		primaryStage.setScene(scene);
		primaryStage.show();
	}
}
