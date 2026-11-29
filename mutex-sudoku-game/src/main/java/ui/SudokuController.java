package ui;

import game.Difficulty;
import game.Puzzle;
import game.SudokuGame;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

public class SudokuController {

	private SudokuGame spiel;
	private final Label[][] zellen = new Label[9][9];
	private int gewaehlteZeile = -1;
	private int gewaehlteSpalte = -1;



	/**
	 * Method to create a new game
	 */
	public GridPane createGame() {
		Puzzle rätsel = Puzzle.generatePuzzle(Difficulty.EASY, 1);
		spiel = new SudokuGame(rätsel);

		GridPane spielfeld = new GridPane();
		spielfeld.setAlignment(Pos.CENTER);

		for (int i = 0; i < 9; i++) {
			for (int j = 0; j < 9; j++) {
				Label zelle = erstelleZelle(i, j);
				zellen[i][j] = zelle;
				spielfeld.add(zelle, j, i);
			}
		}
		return spielfeld;
	}

	private Label erstelleZelle(int i, int j) {
		int zahl = spiel.value(i, j);
		String anzeige;
		if (zahl == 0) { anzeige = ""; }
		else { anzeige = "" + zahl; }

		Label zelle = new Label(anzeige);
		zelle.setPrefSize(50, 50);
		zelle.setAlignment(Pos.CENTER);

		int rechts = 1;
		int unten = 1;
		if (j == 2 || j == 5) { rechts = 3; }
		if (i == 2 || i == 5) { unten = 3; }
		zelle.setStyle("-fx-border-color: gray; -fx-font-size: 20px; -fx-border-width: 1 " + rechts + " " + unten + " 1;");

		zelle.setOnMouseClicked(e -> {
			if (gewaehlteZeile != -1) {
				zellen[gewaehlteZeile][gewaehlteSpalte].setStyle(createStyle(gewaehlteZeile, gewaehlteSpalte, false));
			}
			gewaehlteZeile = i;
			gewaehlteSpalte = j;
			zellen[i][j].setStyle(createStyle(i, j, true));
		});
		return zelle;
	}
	public String createStyle(int i, int j, boolean chosen) {
		int rechts = 1;
		int unten = 1;
		if (j == 2 || j == 5) { rechts = 3; }
		if (i == 2 || i == 5) { unten = 3; }
		String style = "-fx-border-color: gray; -fx-font-size: 20px; -fx-border-width: 1 " + rechts + " " + unten + " 1;";

		if (chosen) {
			style = style + " -fx-background-color: #cfe8ff;";
		}
		return style;
	}
}
