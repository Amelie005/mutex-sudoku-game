package ui;

import game.Difficulty;
import game.Puzzle;
import game.SudokuGame;
import java.util.Random;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Controller for the game screen.
 * Builds the board and the side panel and reacts to clicks and key presses.
 * The rules of the game are handled by {@link SudokuGame}, this class only shows its current state.
 */
public class SudokuController {

	/** The game that is currently played. */
	private SudokuGame spiel;

	/** The 81 cells of the board. */
	private final StackPane[][] zellen = new StackPane[9][9];

	/** The label for the big number of each cell. */
	private final Label[][] werte = new Label[9][9];

	/** The small note labels of each cell, index 1-9 is used. */
	private final Label[][][] notizen = new Label[9][9][10];

	/** Row of the selected cell, -1 if no cell is selected. */
	private int gewaehlteZeile = -1;

	/** Column of the selected cell, -1 if no cell is selected. */
	private int gewaehlteSpalte = -1;

	/** True if numbers are entered as notes. */
	private boolean notizModus = false;

	/** Shows the number of mistakes or if the game is won or lost. */
	private final Label statusLabel = new Label("Fehler: 0/3");

	/** Shows how many cells are filled in correctly. */
	private final ProgressBar fortschrittBalken = new ProgressBar(0);

	/** Text above the progress bar. */
	private final Label fortschrittLabel = new Label();

	/**
	 * Creates a new game with a random puzzle and builds the board.
	 * @param schwierigkeit The difficulty of the puzzle
	 * @return The board with all 81 cells
	 */
	public GridPane createGame(Difficulty schwierigkeit) {
		Puzzle raetsel = Puzzle.generatePuzzle(schwierigkeit, new Random().nextInt(1000000));
		spiel = new SudokuGame(raetsel);

		GridPane spielfeld = new GridPane();
		spielfeld.setAlignment(Pos.CENTER);

		for (int i = 0; i < 9; i++) {
			for (int j = 0; j < 9; j++) {
				spielfeld.add(erstelleZelle(i, j), j, i);
			}
		}
		return spielfeld;
	}

	/**
	 * Builds one cell of the board.
	 * A cell contains the big number and a 3x3 grid for the notes, only one of them is filled at a time.
	 * @param i The row index (0-8)
	 * @param j The column index (0-8)
	 * @return The finished cell
	 */
	private StackPane erstelleZelle(int i, int j) {
		GridPane notizRaster = new GridPane();
		notizRaster.setAlignment(Pos.CENTER);
		for (int n = 1; n <= 9; n++) {
			Label notiz = new Label();
			notiz.setPrefSize(16, 16);
			notiz.setAlignment(Pos.CENTER);
			notiz.setStyle("-fx-font-size: 10px; -fx-text-fill: #555555;");
			notizen[i][j][n] = notiz;
			notizRaster.add(notiz, (n - 1) % 3, (n - 1) / 3);
		}

		Label wert = new Label();
		werte[i][j] = wert;

		StackPane zelle = new StackPane(notizRaster, wert);
		zelle.setPrefSize(50, 50);
		zellen[i][j] = zelle;

		zelle.setOnMouseClicked(e -> {
			int alteZeile = gewaehlteZeile;
			int alteSpalte = gewaehlteSpalte;
			gewaehlteZeile = i;
			gewaehlteSpalte = j;
			if (alteZeile != -1) {
				aktualisiereZelle(alteZeile, alteSpalte);
			}
			aktualisiereZelle(i, j);
		});

		aktualisiereZelle(i, j);
		return zelle;
	}

	/**
	 * Shows the current number, notes and colors of a cell.
	 * All values are taken from the game.
	 * @param i The row index (0-8)
	 * @param j The column index (0-8)
	 */
	private void aktualisiereZelle(int i, int j) {
		int zahl = spiel.value(i, j);
		if (zahl == 0) {
			werte[i][j].setText("");
		} else {
			werte[i][j].setText("" + zahl);
		}

		for (int n = 1; n <= 9; n++) {
			if (spiel.hasNote(i, j, n)) {
				notizen[i][j][n].setText("" + n);
			} else {
				notizen[i][j][n].setText("");
			}
		}

		boolean gewaehlt = (i == gewaehlteZeile && j == gewaehlteSpalte);
		zellen[i][j].setStyle(zellenStyle(i, j, gewaehlt));
		werte[i][j].setStyle(wertStyle(i, j));
	}

	/**
	 * Updates all 81 cells.
	 * Needed after placing a correct number, because the game then also removes notes in other cells.
	 */
	private void aktualisiereAlleZellen() {
		for (int i = 0; i < 9; i++) {
			for (int j = 0; j < 9; j++) {
				aktualisiereZelle(i, j);
			}
		}
	}

	/**
	 * Returns the style of a cell: thin borders, thick borders around the 3x3 blocks
	 * and a blue background if the cell is selected.
	 * @param i The row index (0-8)
	 * @param j The column index (0-8)
	 * @param gewaehlt True if the cell is selected
	 * @return The CSS style of the cell
	 */
	private String zellenStyle(int i, int j, boolean gewaehlt) {
		int rechts = 1;
		int unten = 1;
		if (j == 2 || j == 5) { rechts = 3; }
		if (i == 2 || i == 5) { unten = 3; }
		String style = "-fx-border-color: gray; -fx-border-width: 1 " + rechts + " " + unten + " 1;";

		if (gewaehlt) {
			style = style + " -fx-background-color: #cfe8ff;";
		}
		return style;
	}

	/**
	 * Returns the style of the number in a cell.
	 * Given numbers are bold, wrong numbers are red and own correct numbers are blue.
	 * @param i The row index (0-8)
	 * @param j The column index (0-8)
	 * @return The CSS style of the number
	 */
	private String wertStyle(int i, int j) {
		String style = "-fx-font-size: 20px;";
		if (spiel.isGiven(i, j)) {
			style = style + " -fx-font-weight: bold; -fx-text-fill: black;";
		} else if (spiel.isWrong(i, j)) {
			style = style + " -fx-text-fill: red;";
		} else {
			style = style + " -fx-text-fill: #1a5fb4;";
		}
		return style;
	}

	/**
	 * Handles a key press.
	 * The keys 1-9 set a number, backspace and delete clear the selected cell.
	 * @param code The pressed key
	 */
	public void verarbeiteTaste(KeyCode code) {
		if (code == KeyCode.BACK_SPACE || code == KeyCode.DELETE) {
			loescheZelle();
			return;
		}

		int zahl;
		switch (code) {
			case DIGIT1: zahl = 1; break;
			case DIGIT2: zahl = 2; break;
			case DIGIT3: zahl = 3; break;
			case DIGIT4: zahl = 4; break;
			case DIGIT5: zahl = 5; break;
			case DIGIT6: zahl = 6; break;
			case DIGIT7: zahl = 7; break;
			case DIGIT8: zahl = 8; break;
			case DIGIT9: zahl = 9; break;
			default: return;
		}
		setzeZahl(zahl);
	}

	/**
	 * Sets a number or a note in the selected cell, depending on the note mode.
	 * Used by the keyboard and by the number pad.
	 * @param zahl The number to set (1-9)
	 */
	public void setzeZahl(int zahl) {
		if (gewaehlteZeile == -1) {
			return;
		}

		if (notizModus) {
			spiel.toggleNote(gewaehlteZeile, gewaehlteSpalte, zahl);
			aktualisiereZelle(gewaehlteZeile, gewaehlteSpalte);
			return;
		}

		spiel.place(gewaehlteZeile, gewaehlteSpalte, zahl);
		aktualisiereAlleZellen();
		aktualisiereStatus();
		aktualisiereFortschritt();
	}

	/**
	 * Clears a wrong number or the notes of the selected cell.
	 * Used by the keyboard and by the delete button.
	 */
	public void loescheZelle() {
		if (gewaehlteZeile == -1) {
			return;
		}

		if (spiel.erase(gewaehlteZeile, gewaehlteSpalte)) {
			aktualisiereZelle(gewaehlteZeile, gewaehlteSpalte);
		}
	}

	/**
	 * Updates the status label with the number of mistakes,
	 * or shows that the game is won or lost.
	 */
	private void aktualisiereStatus() {
		if (spiel.status() == SudokuGame.Status.LOST) {
			statusLabel.setText("Verloren! (" + SudokuGame.MAX_MISTAKES + " Fehler)");
		} else if (spiel.status() == SudokuGame.Status.WON) {
			statusLabel.setText("Gewonnen!");
		} else {
			statusLabel.setText("Fehler: " + spiel.mistakes() + "/" + SudokuGame.MAX_MISTAKES);
		}
	}

	/**
	 * Updates the progress bar and its text.
	 * Given numbers count as correct as well.
	 */
	private void aktualisiereFortschritt() {
		int richtig = spiel.correctCount();
		fortschrittLabel.setText("Fortschritt: " + richtig + "/81");
		fortschrittBalken.setProgress(richtig / 81.0);
	}

	/**
	 * Returns the status label so it can be placed in the window.
	 * @return The status label
	 */
	public Label getStatusleiste() {
		statusLabel.setStyle("-fx-font-size: 18px; -fx-padding: 10;");
		return statusLabel;
	}

	/**
	 * Builds the side panel with the progress bar, the note mode button,
	 * the number pad and the delete button.
	 * @return The side panel
	 */
	public VBox erstelleSeitenleiste() {
		GridPane ziffernfeld = new GridPane();
		ziffernfeld.setHgap(8);
		ziffernfeld.setVgap(8);

		for (int k = 1; k <= 9; k++) {
			Button knopf = new Button("" + k);
			knopf.setPrefSize(64, 64);
			knopf.setStyle("-fx-font-size: 22px;");
			int zahl = k;
			knopf.setOnAction(e -> setzeZahl(zahl));
			ziffernfeld.add(knopf, (k - 1) % 3, (k - 1) / 3);
		}

		Button loeschen = new Button("Löschen");
		loeschen.setPrefWidth(208);
		loeschen.setStyle("-fx-font-size: 16px;");
		loeschen.setOnAction(e -> loescheZelle());

		ToggleButton notizKnopf = new ToggleButton("Notizmodus: aus");
		notizKnopf.setPrefWidth(208);
		notizKnopf.setStyle("-fx-font-size: 16px;");
		notizKnopf.setOnAction(e -> {
			notizModus = notizKnopf.isSelected();
			if (notizModus) {
				notizKnopf.setText("Notizmodus: an");
			} else {
				notizKnopf.setText("Notizmodus: aus");
			}
		});

		fortschrittBalken.setPrefWidth(208);
		aktualisiereFortschritt();

		VBox seitenleiste = new VBox(12, fortschrittLabel, fortschrittBalken, notizKnopf, ziffernfeld, loeschen);
		seitenleiste.setAlignment(Pos.CENTER);
		seitenleiste.setPadding(new Insets(20));
		return seitenleiste;
	}
}