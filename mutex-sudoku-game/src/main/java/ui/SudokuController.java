package ui;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

import game.Difficulty;
import game.Puzzle;
import game.SudokuGame;
import javafx.application.Platform;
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
import protocol.Message;

public class SudokuController {

	private SudokuGame spiel;
	private final StackPane[][] zellen = new StackPane[9][9];
	private final Label[][] werte = new Label[9][9];
	private final Label[][][] notizen = new Label[9][9][10];

	private int gewaehlteZeile = -1;
	private int gewaehlteSpalte = -1;
	private boolean notizModus = false;

	private boolean multiplayer = false;
	private boolean isHost = false;
	private String ownPeerId;
	private Consumer<Message> outboundSender;
	private String gameOverWinnerId;
	private boolean gameOverReceived = false;

	private final Map<String, Integer> opponentProgress = new HashMap<>();

	private final Label statusLabel = new Label("Fehler: 0/3");
	private final ProgressBar fortschrittBalken = new ProgressBar(0);
	private final Label fortschrittLabel = new Label();
	private final ProgressBar gegnerFortschrittBalken = new ProgressBar(0);
	private final Label gegnerFortschrittLabel = new Label("Gegner: 0/81");

	public void configureMultiplayer(
			boolean multiplayer,
			boolean isHost,
			String ownPeerId,
			Consumer<Message> outboundSender) {
		this.multiplayer = multiplayer;
		this.isHost = isHost;
		this.ownPeerId = ownPeerId;
		this.outboundSender = outboundSender;
		this.gameOverReceived = false;
		this.gameOverWinnerId = null;
		this.opponentProgress.clear();
		aktualisiereSichtbarkeitGegner();
	}

	public GridPane createGame(Difficulty schwierigkeit) {
		return createGame(Puzzle.generatePuzzle(schwierigkeit, new Random().nextInt(1000000)));
	}

	public GridPane createGame(Puzzle raetsel) {
		spiel = new SudokuGame(raetsel);

		GridPane spielfeld = new GridPane();
		spielfeld.setAlignment(Pos.CENTER);

		for (int i = 0; i < 9; i++) {
			for (int j = 0; j < 9; j++) {
				spielfeld.add(erstelleZelle(i, j), j, i);
			}
		}
		aktualisiereFortschritt();
		aktualisiereStatus();
		return spielfeld;
	}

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

	private void aktualisiereZelle(int i, int j) {
		int zahl = spiel.value(i, j);
		werte[i][j].setText(zahl == 0 ? "" : String.valueOf(zahl));

		for (int n = 1; n <= 9; n++) {
			notizen[i][j][n].setText(spiel.hasNote(i, j, n) ? String.valueOf(n) : "");
		}

		boolean gewaehlt = (i == gewaehlteZeile && j == gewaehlteSpalte);
		zellen[i][j].setStyle(zellenStyle(i, j, gewaehlt));
		werte[i][j].setStyle(wertStyle(i, j));
	}

	private void aktualisiereAlleZellen() {
		for (int i = 0; i < 9; i++) {
			for (int j = 0; j < 9; j++) {
				aktualisiereZelle(i, j);
			}
		}
	}

	private String zellenStyle(int i, int j, boolean gewaehlt) {
		int rechts = (j == 2 || j == 5) ? 3 : 1;
		int unten = (i == 2 || i == 5) ? 3 : 1;
		String style = "-fx-border-color: gray; -fx-border-width: 1 " + rechts + " " + unten + " 1;";
		if (gewaehlt) {
			style += " -fx-background-color: #cfe8ff;";
		}
		return style;
	}

	private String wertStyle(int i, int j) {
		String style = "-fx-font-size: 20px;";
		if (spiel.isGiven(i, j)) {
			style += " -fx-font-weight: bold; -fx-text-fill: black;";
		} else if (spiel.isWrong(i, j)) {
			style += " -fx-text-fill: red;";
		} else {
			style += " -fx-text-fill: #1a5fb4;";
		}
		return style;
	}

	public void verarbeiteTaste(KeyCode code) {
		if (eingabeGesperrt()) {
			return;
		}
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

	public void setzeZahl(int zahl) {
		if (gewaehlteZeile == -1 || eingabeGesperrt()) {
			return;
		}

		if (notizModus) {
			spiel.toggleNote(gewaehlteZeile, gewaehlteSpalte, zahl);
			aktualisiereZelle(gewaehlteZeile, gewaehlteSpalte);
			return;
		}

		SudokuGame.PlaceResult result = spiel.place(gewaehlteZeile, gewaehlteSpalte, zahl);
		aktualisiereAlleZellen();
		aktualisiereStatus();
		aktualisiereFortschritt();

		if (multiplayer && outboundSender != null && result != SudokuGame.PlaceResult.REJECTED) {
			outboundSender.accept(new Message.ProgressUpdate(ownPeerId, spiel.correctCount(), spiel.mistakes()));
			if (spiel.status() == SudokuGame.Status.WON) {
				outboundSender.accept(new Message.PlayerFinished(ownPeerId, System.currentTimeMillis()));
			} else if (spiel.status() == SudokuGame.Status.LOST) {
				outboundSender.accept(new Message.PlayerLost(ownPeerId));
			}
		}
	}

	public void loescheZelle() {
		if (gewaehlteZeile == -1 || eingabeGesperrt()) {
			return;
		}

		if (spiel.erase(gewaehlteZeile, gewaehlteSpalte)) {
			aktualisiereZelle(gewaehlteZeile, gewaehlteSpalte);
		}
	}

	public void handleIncomingMessage(Message message) {
		if (!multiplayer) {
			return;
		}
		Platform.runLater(() -> {
			switch (message) {
				case Message.ProgressUpdate update -> {
					int clamped = Math.max(0, Math.min(81, update.correctCount()));
					opponentProgress.put(update.peerId(), clamped);
					aktualisiereGegnerFortschritt(update.peerId(), clamped, update.mistakes());
				}
				case Message.GameOver gameOver -> {
					gameOverReceived = true;
					gameOverWinnerId = gameOver.winnerId();
					aktualisiereStatus();
				}
				default -> {
				}
			}
		});
	}

	private void aktualisiereGegnerFortschritt(String peerId, int correctCount, int mistakes) {
		gegnerFortschrittLabel.setText("Gegner (" + peerId + "): " + correctCount + "/81 (Fehler: " + mistakes + ")");
		gegnerFortschrittBalken.setProgress(correctCount / 81.0);
	}

	private boolean eingabeGesperrt() {
		return spiel.status() == SudokuGame.Status.WON
				|| spiel.status() == SudokuGame.Status.LOST
				|| gameOverReceived;
	}

	private void aktualisiereStatus() {
		if (multiplayer && gameOverReceived) {
			if (gameOverWinnerId == null) {
				statusLabel.setText("Unentschieden / Alle ausgeschieden.");
			} else if (gameOverWinnerId.equals(ownPeerId)) {
				statusLabel.setText("Gewonnen!");
			} else {
				statusLabel.setText("Verloren! Sieger: " + gameOverWinnerId);
			}
			return;
		}
		if (spiel.status() == SudokuGame.Status.LOST) {
			statusLabel.setText("Verloren! (" + SudokuGame.MAX_MISTAKES + " Fehler)");
		} else if (spiel.status() == SudokuGame.Status.WON) {
			statusLabel.setText(isHost ? "Gewonnen! (Warte auf Bestätigung)" : "Fertig! Warte auf Host-Entscheidung...");
		} else {
			statusLabel.setText("Fehler: " + spiel.mistakes() + "/" + SudokuGame.MAX_MISTAKES);
		}
	}

	private void aktualisiereFortschritt() {
		int richtig = spiel.correctCount();
		fortschrittLabel.setText("Eigener Fortschritt: " + richtig + "/81");
		fortschrittBalken.setProgress(richtig / 81.0);
	}

	private void aktualisiereSichtbarkeitGegner() {
		gegnerFortschrittLabel.setVisible(multiplayer);
		gegnerFortschrittLabel.setManaged(multiplayer);
		gegnerFortschrittBalken.setVisible(multiplayer);
		gegnerFortschrittBalken.setManaged(multiplayer);
	}

	public Label getStatusleiste() {
		statusLabel.setStyle("-fx-font-size: 18px; -fx-padding: 10;");
		return statusLabel;
	}

	public VBox erstelleSeitenleiste() {
		GridPane ziffernfeld = new GridPane();
		ziffernfeld.setHgap(8);
		ziffernfeld.setVgap(8);

		for (int k = 1; k <= 9; k++) {
			Button knopf = new Button(String.valueOf(k));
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
			notizKnopf.setText(notizModus ? "Notizmodus: an" : "Notizmodus: aus");
		});

		fortschrittBalken.setPrefWidth(208);
		gegnerFortschrittBalken.setPrefWidth(208);
		aktualisiereFortschritt();
		aktualisiereSichtbarkeitGegner();

		VBox seitenleiste = new VBox(
				12,
				fortschrittLabel,
				fortschrittBalken,
				gegnerFortschrittLabel,
				gegnerFortschrittBalken,
				notizKnopf,
				ziffernfeld,
				loeschen
		);
		seitenleiste.setAlignment(Pos.CENTER);
		seitenleiste.setPadding(new Insets(20));
		return seitenleiste;
	}
}