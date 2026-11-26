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
		GridPane spielfeld = new GridPane();
		spielfeld.setAlignment(Pos.CENTER);
		Puzzle rätsel = Puzzle.generatePuzzle(Difficulty.EASY, 1);
		SudokuGame spiel = new SudokuGame(rätsel);
		rahmen.setCenter(spielfeld);
		for(int i = 0; i < 9; i++) {
			for(int j = 0; j < 9; j++) {
				int zahl = spiel.value(i, j);
				String anzeige;
				if(zahl == 0) {anzeige = "";}
				else{anzeige = "" + zahl;}
				Label zelle = new Label(anzeige);
				zelle.setPrefSize(50, 50); // Setzt die Größe jeder einzelne Zelle.
				zelle.setAlignment(Pos.CENTER);
				int rechts = 1;
				int unten = 1;
				if(j==2 || j==5){
					rechts = 3;
				}
				if(i==2 || i==5){
					unten = 3;
				}

				zelle.setStyle("-fx-border-color: gray; -fx-font-size: 20px; -fx-border-width: 1 " + rechts + " " + unten + " 1;");
				spielfeld.add(zelle,j, i);
			}
		}

		Scene scene = new Scene(rahmen, 900, 650);
		primaryStage.setScene(scene);
		primaryStage.show();
	}
}
